// Supabase Edge Function: send-fcm-notification
// Mengirim push notification melalui FCM HTTP v1 API menggunakan Secret FCM_SERVICE_ACCOUNT_JSON
// serta membersihkan token invalid (UNREGISTERED) pada tabel residents secara otomatis.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2";

interface FcmRequestPayload {
  residentIds?: string[];
  targetRole?: string;
  broadcastAll?: boolean;
  channel: "panic" | "finance" | "announcement" | "patrol" | "message" | "letter";
  title: string;
  body: string;
  referenceId?: string;
}

async function getGoogleAccessToken(serviceAccount: {
  client_email: string;
  private_key: string;
}): Promise<string> {
  const now = Math.floor(Date.now() / 1000);
  const header = btoa(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const claim = btoa(
    JSON.stringify({
      iss: serviceAccount.client_email,
      scope: "https://www.googleapis.com/auth/firebase.messaging",
      aud: "https://oauth2.googleapis.com/token",
      exp: now + 3600,
      iat: now,
    })
  );

  const pem = serviceAccount.private_key
    .replace("-----BEGIN PRIVATE KEY-----", "")
    .replace("-----END PRIVATE KEY-----", "")
    .replace(/\n/g, "");
  const keyBytes = Uint8Array.from(atob(pem), (c) => c.charCodeAt(0));
  const cryptoKey = await crypto.subtle.importKey(
    "pkcs8",
    keyBytes.buffer,
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"]
  );

  const unsigned = `${header}.${claim}`;
  const sig = await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5",
    cryptoKey,
    new TextEncoder().encode(unsigned)
  );
  const encodedSig = btoa(String.fromCharCode(...new Uint8Array(sig)))
    .replace(/\+/g, "-")
    .replace(/\//g, "_")
    .replace(/=+$/, "");

  const jwt = `${header}.${claim}.${encodedSig}`;
  const tokenRes = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion: jwt,
    }),
  });
  const tokenJson = await tokenRes.json();
  return tokenJson.access_token;
}

Deno.serve(async (req) => {
  try {
    const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
    const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
    const fcmSaRaw = Deno.env.get("FCM_SERVICE_ACCOUNT_JSON") ?? "";

    if (!supabaseUrl || !serviceRoleKey || !fcmSaRaw) {
      return new Response(
        JSON.stringify({ error: "Missing required Edge Function secrets" }),
        { status: 500, headers: { "Content-Type": "application/json" } }
      );
    }

    const payload: FcmRequestPayload = await req.json();
    const serviceAccount = JSON.parse(fcmSaRaw);
    const supabase = createClient(supabaseUrl, serviceRoleKey);

    let query = supabase
      .from("residents")
      .select("id, fcm_token, role")
      .not("fcm_token", "is", null)
      .neq("fcm_token", "");

    if (payload.residentIds && payload.residentIds.length > 0) {
      query = query.in("id", payload.residentIds);
    } else if (payload.targetRole) {
      query = query.eq("role", payload.targetRole);
    }

    const { data: targets, error } = await query;
    if (error) throw error;

    const accessToken = await getGoogleAccessToken(serviceAccount);
    const projectId = serviceAccount.project_id;
    const fcmEndpoint = `https://fcm.googleapis.com/v1/projects/${projectId}/messages:send`;

    const invalidResidentIds: string[] = [];
    let sentCount = 0;

    for (const resident of targets ?? []) {
      const res = await fetch(fcmEndpoint, {
        method: "POST",
        headers: {
          Authorization: `Bearer ${accessToken}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          message: {
            token: resident.fcm_token,
            notification: {
              title: payload.title,
              body: payload.body,
            },
            android: {
              priority: payload.channel === "panic" ? "HIGH" : "NORMAL",
              notification: {
                channel_id: `warga_${payload.channel}`,
              },
            },
            data: {
              channel: payload.channel,
              referenceId: payload.referenceId ?? "",
            },
          },
        }),
      });

      if (res.ok) {
        sentCount++;
      } else {
        const errBody = await res.text();
        if (errBody.includes("UNREGISTERED") || errBody.includes("INVALID_ARGUMENT")) {
          invalidResidentIds.push(resident.id);
        }
      }
    }

    if (invalidResidentIds.length > 0) {
      await supabase
        .from("residents")
        .update({ fcm_token: null })
        .in("id", invalidResidentIds);
    }

    return new Response(
      JSON.stringify({ sentCount, cleanedTokens: invalidResidentIds.length }),
      { status: 200, headers: { "Content-Type": "application/json" } }
    );
  } catch (err) {
    return new Response(JSON.stringify({ error: String(err) }), {
      status: 500,
      headers: { "Content-Type": "application/json" },
    });
  }
});
