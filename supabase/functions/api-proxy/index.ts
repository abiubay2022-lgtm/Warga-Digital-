// Universal Server-Side Backend Proxy (Deno / Edge Function / Node-compatible)
// Simpan seluruh API key & secret hanya di Environment Server (jangan pernah di APK):
// - STORAGE_PROVIDER=supabase | firebase | custom
// - SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY (jika memakai Supabase)
// - FIREBASE_PROJECT_ID, FIREBASE_API_KEY (jika memakai Firebase REST)
// - CUSTOM_BACKEND_URL, CUSTOM_BACKEND_TOKEN (jika memakai server sendiri)

import { serve } from "https://deno.land/std@0.177.0/http/server.ts";

const provider = (Deno.env.get("STORAGE_PROVIDER") ?? "supabase").toLowerCase();

serve(async (req: Request) => {
  const url = new URL(req.url);
  const path = url.pathname.replace(/^\/api-proxy/, "");
  const authHeader = req.headers.get("authorization") ?? "";

  if (req.method === "OPTIONS") {
    return new Response("ok", {
      headers: {
        "Access-Control-Allow-Origin": "*",
        "Access-Control-Allow-Headers": "authorization, content-type",
        "Access-Control-Allow-Methods": "GET, POST, PUT, DELETE, OPTIONS",
      },
    });
  }

  // Autentikasi pengguna dilakukan server -> kembalikan session JWT jangka pendek
  if (path === "/auth/login" && req.method === "POST") {
    const body = await req.json();
    if (provider === "firebase") {
      const apiKey = Deno.env.get("FIREBASE_API_KEY") ?? "";
      const resp = await fetch(
        `https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=${apiKey}`,
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ ...body, returnSecureToken: true }),
        },
      );
      const data = await resp.json();
      return Response.json(
        { token: data.idToken ?? "", userId: data.localId ?? "", message: data.error?.message },
        { status: resp.status },
      );
    }

    const supaUrl = Deno.env.get("SUPABASE_URL") ?? "";
    const supaKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
    const resp = await fetch(`${supaUrl}/auth/v1/token?grant_type=password`, {
      method: "POST",
      headers: { "Content-Type": "application/json", apikey: supaKey },
      body: JSON.stringify(body),
    });
    const data = await resp.json();
    return Response.json(
      { token: data.access_token ?? "", userId: data.user?.id ?? "", message: data.error_description },
      { status: resp.status },
    );
  }

  // Endpoint koleksi generik: GET /collections/{table}, PUT/DELETE /collections/{table}/{id}
  const match = path.match(/^\/collections\/([^/]+)(?:\/([^/]+))?$/);
  if (match) {
    const table = match[1];
    const recordId = match[2];

    if (provider === "firebase") {
      const projectId = Deno.env.get("FIREBASE_PROJECT_ID") ?? "";
      const apiKey = Deno.env.get("FIREBASE_API_KEY") ?? "";
      const base = `https://firestore.googleapis.com/v1/projects/${projectId}/databases/(default)/documents`;
      if (req.method === "GET") {
        const resp = await fetch(`${base}/${table}?pageSize=500&key=${apiKey}`, {
          headers: authHeader ? { Authorization: authHeader } : {},
        });
        const raw = await resp.json();
        const items = (raw.documents ?? [])
          .map((d: { fields?: { payload_json?: { stringValue?: string } } }) => d.fields?.payload_json?.stringValue)
          .filter(Boolean)
          .map((s: string) => JSON.parse(s));
        return Response.json(items, { status: resp.status });
      }
      if (req.method === "PUT" && recordId) {
        const payload = await req.text();
        const resp = await fetch(`${base}/${table}/${recordId}?key=${apiKey}`, {
          method: "PATCH",
          headers: {
            "Content-Type": "application/json",
            ...(authHeader ? { Authorization: authHeader } : {}),
          },
          body: JSON.stringify({
            fields: {
              id: { stringValue: recordId },
              payload_json: { stringValue: payload },
            },
          }),
        });
        return new Response(await resp.text(), { status: resp.status });
      }
      if (req.method === "DELETE" && recordId) {
        const resp = await fetch(`${base}/${table}/${recordId}?key=${apiKey}`, {
          method: "DELETE",
          headers: authHeader ? { Authorization: authHeader } : {},
        });
        return new Response(null, { status: resp.status });
      }
    }

    // Default server adapter: Supabase
    const supaUrl = Deno.env.get("SUPABASE_URL") ?? "";
    const supaKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
    const supaHeaders = {
      apikey: supaKey,
      Authorization: `Bearer ${supaKey}`,
      "Content-Type": "application/json",
    };
    if (req.method === "GET") {
      const resp = await fetch(`${supaUrl}/rest/v1/${table}?select=*`, { headers: supaHeaders });
      return new Response(await resp.text(), { status: resp.status, headers: { "Content-Type": "application/json" } });
    }
    if (req.method === "PUT") {
      const payload = await req.text();
      const resp = await fetch(`${supaUrl}/rest/v1/${table}`, {
        method: "POST",
        headers: { ...supaHeaders, Prefer: "resolution=merge-duplicates" },
        body: payload,
      });
      return new Response(await resp.text(), { status: resp.status });
    }
    if (req.method === "DELETE" && recordId) {
      const resp = await fetch(`${supaUrl}/rest/v1/${table}?id=eq.${encodeURIComponent(recordId)}`, {
        method: "DELETE",
        headers: supaHeaders,
      });
      return new Response(null, { status: resp.status });
    }
  }

  return Response.json({ error: "Endpoint proxy tidak ditemukan" }, { status: 404 });
});
