# Panduan Lengkap Setup GitHub, Backend Proxy & Aktivasi — Sistem Warga Digital

Dokumen ini memandu Anda dari awal hingga aplikasi **Sistem Warga Digital** (`com.aistudio.wargadigital.swdapp`) ter-build menjadi APK di GitHub, terhubung ke penyedia backend pilihan Anda (**Supabase**, **Firebase**, **Server Sendiri / Custom API**, atau **Mode Lokal**), dan siap dipakai oleh warga tanpa menyertakan satu pun API key atau secret di dalam file APK.

---

## Daftar Isi
1. [Arsitektur Keamanan (Zero API Key di APK)](#1-arsitektur-keamanan-zero-api-key-di-apk)
2. [Bagian 1 — Setup GitHub & Build APK Otomatis](#2-bagian-1--setup-github--build-apk-otomatis)
3. [Bagian 2 — Setup Penyedia Backend](#3-bagian-2--setup-penyedia-backend)
   - [Opsi A: Supabase (Direkomendasikan)](#opsi-a-supabase-direkomendasikan)
   - [Opsi B: Firebase (Firestore + Auth + FCM)](#opsi-b-firebase-firestore--auth--fcm)
   - [Opsi C: Server Sendiri / Custom REST API](#opsi-c-server-sendiri--custom-rest-api)
   - [Opsi D: Mode Offline Lokal (`LOCAL_ONLY`)](#opsi-d-mode-offline-lokal-local_only)
4. [Bagian 3 — Setup Push Notification (FCM)](#4-bagian-3--setup-push-notification-fcm)
5. [Bagian 4 — Menghubungkan APK ke Backend Proxy](#5-bagian-4--menghubungkan-apk-ke-backend-proxy)
6. [Bagian 5 — Aktivasi Aplikasi Sampai Siap Pakai](#6-bagian-5--aktivasi-aplikasi-sampai-siap-pakai)
7. [Checklist Verifikasi Akhir](#7-checklist-verifikasi-akhir)

---

## 1. Arsitektur Keamanan (Zero API Key di APK)

```text
[ APK Android Warga Digital ]
  - Hanya menyimpan URL publik proxy (opsional) & token sesi JWT user saat login
  - TIDAK ADA API key Supabase/Firebase/Password Admin di dalam APK
            │
            ▼ (HTTPS + Bearer JWT)
[ Server Backend Proxy (api-proxy) ]
  - Menyimpan seluruh API key & Service Role Key secara aman di Server Env/Secrets
            │
            ├──▶ Supabase (PostgreSQL + Storage + Auth)
            ├──▶ Firebase (Firestore + Firebase Auth)
            └──▶ Server Sendiri / MySQL / PostgreSQL / Node.js / VPS
```

Keuntungan arsitektur ini:
- **APK aman dibagikan** ke warga atau diunggah ke GitHub Release tanpa risiko kebocoran API key.
- **Fleksibel ganti backend**: Anda dapat berpindah antara Supabase, Firebase, atau server lain cukup dengan mengubah environment variable di server proxy tanpa merilis ulang APK.
- **Tetap berjalan offline**: Database **Room** di perangkat menyimpan cache lokal dan antrean sinkronisasi (`SyncOutbox`), lalu menyinkronkan otomatis saat online.

---

## 2. Bagian 1 — Setup GitHub & Build APK Otomatis

Workflow GitHub Actions sudah tersedia di file **`.github/workflows/build-apk.yml`**.

### Langkah 2.1 — Push Kode ke GitHub
1. Buat repository baru di GitHub (disarankan **Private** jika repository juga memuat dokumentasi internal lingkungan Anda, atau **Public** karena sudah bebas API key).
2. Dari AI Studio, gunakan tombol **GitHub** untuk menghubungkan dan push seluruh kode project ke branch `main`.
   *(Atau download ZIP project dari AI Studio lalu upload/push ke GitHub via Git CLI.)*

### Langkah 2.2 — Atur Repository Variables (Non-Rahasia)
Buka repository GitHub Anda → **Settings** → **Secrets and variables** → **Actions** → pilih tab **Variables** (bukan Secrets) → klik **New repository variable**:

| Nama Variable | Contoh Nilai | Keterangan |
|---|---|---|
| `BACKEND_PROVIDER` | `AUTO` (atau `BACKEND_PROXY` / `LOCAL_ONLY`) | Mode routing backend bawaan APK |
| `BACKEND_PROXY_URL` | `https://<project-ref>.supabase.co/functions/v1/api-proxy` | URL publik server proxy Anda (kosongkan jika ingin diatur nanti dari dalam aplikasi) |

> **Catatan:** Variable di atas bersifat publik dan aman masuk ke `BuildConfig` APK. Jangan pernah menaruh API key atau password di tab Variables.

### Langkah 2.3 — (Opsional) Setup Signing Keystore untuk Release APK
Workflow GitHub Actions otomatis membuat **Debug APK** tanpa perlu setup tambahan. Jika Anda juga ingin menghasilkan **Signed Release APK** untuk distribusi resmi atau Google Play:

1. Buat keystore rilis di komputer Anda (ingat alias wajib `upload` sesuai konfigurasi `app/build.gradle.kts`):
   ```bash
   keytool -genkeypair -v \
     -keystore my-upload-key.jks \
     -alias upload \
     -keyalg RSA \
     -keysize 2048 \
     -validity 10000
   ```
2. Konversi file keystore ke format Base64:
   - **macOS / Linux:**
     ```bash
     base64 -i my-upload-key.jks | tr -d '\n' > keystore.b64
     ```
   - **Windows PowerShell:**
     ```powershell
     [Convert]::ToBase64String([IO.File]::ReadAllBytes("my-upload-key.jks")) | Set-Content keystore.b64
     ```
3. Buka GitHub Repo → **Settings** → **Secrets and variables** → **Actions** → tab **Secrets** → klik **New repository secret** dan tambahkan 3 secret berikut:
   - `RELEASE_KEYSTORE_BASE64`: isi dari file `keystore.b64`
   - `STORE_PASSWORD`: password keystore yang Anda buat
   - `KEY_PASSWORD`: password key alias `upload`

### Langkah 2.4 — Menjalankan Build & Mengunduh APK
1. Setiap kali ada `push` ke branch `main`/`master` atau Anda menjalankan manual via tab **Actions** → **Build Android APK** → **Run workflow**:
2. Setelah workflow selesai (status hijau), buka detail run tersebut → scroll ke bagian **Artifacts**:
   - **`warga-digital-debug-apk`** → berisi `app-debug.apk` (siap langsung diinstal di HP Android).
   - **`warga-digital-release-apk`** → berisi `app-release.apk` (muncul jika keystore Release sudah dikonfigurasi).
3. Jika Anda membuat tag versi di GitHub (misalnya `v1.0.0`), GitHub Actions otomatis membuat halaman **GitHub Releases** berisi file APK yang mudah diunduh warga.

---

## 3. Bagian 2 — Setup Penyedia Backend

Pilih **salah satu** penyedia backend di bawah ini sesuai kebutuhan Anda.

---

### Opsi A: Supabase (Direkomendasikan)

Kode fungsi proxy bawaan sudah tersedia di **`supabase/functions/api-proxy/index.ts`**.

#### A.1 — Buat Project & Siapkan Tabel Database
1. Daftar / login ke [Supabase Dashboard](https://supabase.com/dashboard) → klik **New project**.
2. Pilih region terdekat (misal `Southeast Asia (Singapore)`).
3. Buka menu **SQL Editor** → **New query**, lalu jalankan script SQL berikut untuk membuat seluruh tabel koleksi yang disinkronkan aplikasi:

```sql
-- Script pembuatan seluruh tabel Sistem Warga Digital
-- Jalankan di Supabase SQL Editor

DO $$
DECLARE
  t TEXT;
  tables TEXT[] := ARRAY[
    'residents', 'payments', 'cash_flow', 'jimpitan_history', 'patrol_schedule',
    'announcements', 'panic_alerts', 'private_messages', 'notifications',
    'bill_templates', 'expenses', 'historical_financials', 'budget_items',
    'work_programs', 'patrol_groups', 'refund_requests', 'participations',
    'events', 'polls', 'elections', 'nominations', 'leadership_history',
    'suggestions', 'letter_requests', 'guest_reports', 'security_reports',
    'assets', 'bookings', 'home_monitoring_requests', 'waste_categories',
    'waste_deposits', 'fundraising_campaigns', 'donations',
    'emergency_contacts', 'audit_logs', 'app_settings'
  ];
BEGIN
  FOREACH t IN ARRAY tables LOOP
    EXECUTE format(
      'CREATE TABLE IF NOT EXISTS public.%I (
         id TEXT PRIMARY KEY
       );', t
    );
    -- Aktifkan RLS di setiap tabel (akses dilakukan server proxy dengan service role setelah verifikasi sesi)
    EXECUTE format('ALTER TABLE public.%I ENABLE ROW LEVEL SECURITY;', t);
  END LOOP;
END $$;
```

> **Catatan Skema Kolom:** Karena `supabase/functions/api-proxy/index.ts` melakukan `POST /rest/v1/{table}` dengan payload JSON langsung dari model Kotlin, tambahkan kolom sesuai field JSON pada model di `core/model/` (misalnya `residents`: `name`, `address`, `phone`, `role`, `status`, `fcm_token`, `fee_allocation_history`, dll.) atau ubah adapter proxy agar membungkus record dalam kolom `payload JSONB`.

#### A.2 — Buat Storage Bucket Media
1. Di Supabase Dashboard → buka menu **Storage** → klik **New bucket**.
2. Nama bucket: **`warga-media`**.
3. Atur akses bucket sesuai kebutuhan (Private dengan signed URL via proxy, atau Public read untuk foto profil/logo cluster).

#### A.3 — Set Secrets & Deploy Edge Function `api-proxy`
1. Install Supabase CLI di komputer Anda:
   ```bash
   npm install -g supabase
   supabase login
   supabase link --project-ref <PROJECT_REF_ANDA>
   ```
2. Simpan semua secret **hanya di Supabase Edge Function Secrets** (bukan di APK):
   ```bash
   supabase secrets set \
     STORAGE_PROVIDER=supabase \
     SUPABASE_URL=https://<PROJECT_REF_ANDA>.supabase.co \
     SUPABASE_SERVICE_ROLE_KEY=<SERVICE_ROLE_KEY_DARI_DASHBOARD>
   ```
   *(Catatan: `SUPABASE_URL` dan `SUPABASE_SERVICE_ROLE_KEY` dapat dilihat di **Project Settings → API**.)*
3. Deploy Edge Function `api-proxy`:
   ```bash
   supabase functions deploy api-proxy --no-verify-jwt
   ```
   *(Flag `--no-verify-jwt` dipakai agar aplikasi bisa memanggil `/auth/login` sebelum memiliki token sesi; pastikan verifikasi token dilakukan di endpoint data/mutasi).*
4. URL Proxy Anda yang siap digunakan adalah:
   ```text
   https://<PROJECT_REF_ANDA>.supabase.co/functions/v1/api-proxy
   ```

---

### Opsi B: Firebase (Firestore + Auth + FCM)

Aplikasi Android **tidak** menyimpan API key Firebase di APK. Komunikasi data ke Firestore dan Auth dilakukan melalui server proxy yang menjalankan mode `STORAGE_PROVIDER=firebase`.

#### B.1 — Siapkan Project Firebase
1. Buka [Firebase Console](https://console.firebase.google.com/) → **Create a project**.
2. Aktifkan **Authentication** → **Sign-in method** → aktifkan **Email/Password**.
3. Aktifkan **Cloud Firestore** → klik **Create database** (pilih mode Production, region `asia-southeast2` / `asia-southeast1`).
4. Ambil konfigurasi berikut dari Firebase Console:
   - **Project ID**: dari **Project Settings → General**
   - **Web API Key**: dari **Project Settings → General → Web API Key**

#### B.2 — Atur Firestore Security Rules
Di Firebase Console → **Firestore Database → Rules**, pastikan hanya pengguna terautentikasi atau service account server proxy yang dapat mengakses data:
```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /{collection}/{docId} {
      allow read, write: if request.auth != null;
    }
  }
}
```

#### B.3 — Jalankan Proxy dengan Mode Firebase
Anda dapat men-deploy `supabase/functions/api-proxy/index.ts` ke Deno Deploy, Supabase Edge Function, Cloudflare Worker, atau Node.js dengan environment variable server berikut:
```env
STORAGE_PROVIDER=firebase
FIREBASE_PROJECT_ID=<PROJECT_ID_FIREBASE_ANDA>
FIREBASE_API_KEY=<WEB_API_KEY_FIREBASE_ANDA>
```
Pada mode ini, proxy otomatis menyimpan tiap record dari 36 koleksi ke Firestore (`{collection}/{recordId}`) dengan field `id` dan `payload_json`, serta menangani `/auth/login` via Firebase Identity Toolkit.

---

### Opsi C: Server Sendiri / Custom REST API

Jika Anda memiliki VPS, cPanel Node.js, Go, Laravel, Cloudflare Workers, atau server lokal di pos satpam/RW, Anda cukup menyediakan endpoint REST HTTPS yang memenuhi kontrak `BackendProxyDataSource` berikut:

#### Kontrak Endpoint Wajib

| Method & Path | Header / Body Request | Format Response Sukses (JSON) |
|---|---|---|
| `POST /auth/login` | Body: `{"email": "...", "password": "..."}` | `{"token": "<jwt_sesi>", "userId": "<id_user>"}` |
| `POST /auth/register` | Body: `{"email": "...", "password": "..."}` | `{"userId": "<id_user>"}` |
| `GET /collections/{table}` | Header: `Authorization: Bearer <token>` | Array JSON `[{"id":"...", ...}]` atau `{"items": [...]}` |
| `PUT /collections/{table}/{id}` | Header: `Authorization: Bearer <token>`, Body: JSON objek record | HTTP `200` / `201` |
| `DELETE /collections/{table}/{id}` | Header: `Authorization: Bearer <token>` | HTTP `200` / `204` |
| `POST /storage/upload?path=...` | Header: `Authorization: Bearer <token>`, Body: binary bytes (`application/octet-stream`) | `{"url": "https://.../file.jpg"}` |
| `POST /notifications/fcm` | Header: `Authorization: Bearer <token>`, Body: `{"title":"...","body":"...","channel":"...","residentIds":[...],"topic":"..."}` | HTTP `200` |

#### Daftar 36 Nama `{table}` yang Digunakan Aplikasi:
`residents`, `payments`, `cash_flow`, `jimpitan_history`, `patrol_schedule`, `announcements`, `panic_alerts`, `private_messages`, `notifications`, `bill_templates`, `expenses`, `historical_financials`, `budget_items`, `work_programs`, `patrol_groups`, `refund_requests`, `participations`, `events`, `polls`, `elections`, `nominations`, `leadership_history`, `suggestions`, `letter_requests`, `guest_reports`, `security_reports`, `assets`, `bookings`, `home_monitoring_requests`, `waste_categories`, `waste_deposits`, `fundraising_campaigns`, `donations`, `emergency_contacts`, `audit_logs`, `app_settings`.

> Semua koneksi database (PostgreSQL, MySQL, MongoDB, SQLite server) serta API key FCM hanya berada di server Anda. Aplikasi Android hanya memanggil URL HTTPS proxy Anda (mis. `https://warga-api.domain-anda.com`).

---

### Opsi D: Mode Offline Lokal (`LOCAL_ONLY`)

Jika Anda ingin langsung memakai aplikasi di satu perangkat/tablet pengurus **tanpa menyewa atau mengatur server cloud apa pun**:
1. Tidak perlu mengatur backend maupun URL proxy.
2. Secara otomatis (mode `AUTO` saat URL proxy kosong) atau saat memilih mode **`LOCAL_ONLY`**, seluruh data tersimpan permanen di database **Room (SQLite)** di dalam HP.
3. Anda tetap bisa mencoba semua fitur: Data Warga, Tagihan, Kas RT/Gang, Jimpitan, Jadwal Ronda, Kwitansi PDF, Pemilu, hingga Pengaturan Tampilan Cisanggiri 4.

---

## 4. Bagian 3 — Setup Push Notification (FCM)

Aplikasi sudah memiliki `WargaFcmService` untuk menerima notifikasi prioritas (Panic Alert, Validasi Pembayaran, Pengumuman, Jadwal Ronda, Pesan Pribadi) dan menyimpan token perangkat ke kolom `residents.fcm_token`.

Untuk mengaktifkan pengiriman Push Notification dari server ke HP warga:
1. Di [Firebase Console](https://console.firebase.google.com/), buka **Project Settings → General → Add app → Android**:
   - **Android package name**: `com.aistudio.wargadigital.swdapp`
   - Unduh file `google-services.json`.
   *(Catatan: File `google-services.json` hanya berisi konfigurasi identifikasi project Firebase untuk klien FCM Android, bukan Service Account key).*
   - Untuk build lokal, letakkan di `app/google-services.json`.
   - Untuk GitHub Actions, encode base64 file tersebut jika ingin menyertakannya saat build CI tanpa menaruh di repo publik, atau simpan di repo private Anda.
2. Buat kunci **Service Account** di **Project Settings → Service accounts → Generate new private key** (menghasilkan file `.json`).
3. Simpan isi file Service Account JSON tersebut **hanya di server proxy** sebagai secret `FCM_SERVICE_ACCOUNT_JSON` pada handler endpoint `POST /notifications/fcm` (atau Edge Function `send-fcm-notification`). **Jangan pernah** menaruh Service Account JSON di project Android atau GitHub Variables.

---

## 5. Bagian 4 — Menghubungkan APK ke Backend Proxy

Setelah server proxy aktif (Opsi A, B, atau C) dan Anda mendapatkan URL publik HTTPS-nya:

### Cara 1 — Diubah Langsung dari Dalam Aplikasi (Paling Cepat)
1. Login sebagai **Admin** atau Pengurus/Elevated role.
2. Buka **Drawer Menu** (ikon garis tiga kiri atas) → grup **SISTEM** → **Monitor Sync & FCM**.
3. Pada kartu **Konfigurasi Backend Proxy**:
   - Isi kolom **URL Publik Server Proxy (tanpa API key)** dengan URL server Anda.
   - Pilih mode provider: **`AUTO`** atau **`BACKEND_PROXY`**.
   - Tekan tombol **"Terapkan URL Server Proxy"**.
4. Tekan tombol **"Sinkronkan Sekarang"** dan pastikan status berubah menjadi **Terhubung**.

### Cara 2 — Disematkan Otomatis Saat Build GitHub Actions
1. Isi Variable **`BACKEND_PROXY_URL`** dan **`BACKEND_PROVIDER`** di GitHub Repository Variables (lihat Bagian 1, Langkah 2.2).
2. Jalankan workflow **Build Android APK** di GitHub Actions.
3. Bagikan APK hasil build kepada warga — aplikasi akan langsung terhubung ke server proxy begitu dibuka.

---

## 6. Bagian 5 — Aktivasi Aplikasi Sampai Siap Pakai

Ikuti urutan berikut setelah APK terinstal di HP Admin/Ketua RT/Ketua Gang:

1. **Splash Screen & Halaman Pembuka**
   - Aplikasi menampilkan Splash Screen berlogo **Warga Cisanggiri 4** → lanjut ke Halaman Pembuka → tekan **"MASUK APLIKASI →"**.
2. **Aktivasi Akun Sistem `admin` (Pertama Kali)**
   - Pada halaman Login, pilih tab **"Pengurus / Admin"**.
   - Saat pertama kali dibuka (belum ada password admin yang ditetapkan), akan muncul kartu **"Aktivasi Akun Sistem (admin)"**.
   - Masukkan password baru pilihan Anda (minimal 6 karakter), lalu klik **"Aktifkan & Masuk sebagai admin"**.
   - *(Password ini nantinya bisa diubah kapan saja di menu **Pengaturan → Keamanan Akun**).*
3. **Sesuaikan Identitas Lingkungan & Kop Surat**
   - Masuk ke menu **Pengaturan**:
     - Ubah **Logo Cluster** (via Photo Picker), **Sapaan**, **Judul Pembuka** (mis. `SELAMAT DATANG WARGA CISANGGIRI 4`), **Deskripsi**, **Versi Footer**, dan **Teks Hak Cipta Login**, lalu cek hasilnya dengan tombol **"Pratinjau Halaman Pembuka"**.
     - Atur nama RT/RW/Gang & kop surat untuk cetak Kwitansi dan Surat Pengantar PDF resmi.
4. **Konfigurasi Aturan Keuangan (Non-Retroaktif)**
   - Masuk ke **Pengaturan → Alokasi Iuran & Denda Ronda**:
     - Atur pembagian iuran bulanan (`Kas RT`, `Kas Gang`, `Dana Donasi`, atau pos dana kustom) sesuai bulan berjalan (`Mulai Bulan Ini` / `Khusus 1 Bulan Ini Saja` / `Berlaku ke Depan`).
     - Atur kebijakan Denda Ronda untuk bulan 5 minggu (`defer_and_waive_if_attended`, `max_one_fine_per_month`, `fifth_week_exempt`, atau `strict_every_schedule`).
5. **Input Data Warga & Pembukaan Akses Warga**
   - Masuk ke **Data Warga** untuk mengimpor/menambah data warga (alamat yang mengandung Blok `S6` / `S16` otomatis mengikuti aturan default `Kas Gang Saja` kecuali diubah di riwayat alokasi per warga).
   - Warga kini bisa login melalui tab **"Warga"** dengan memilih namanya dan memasukkan password, atau mendaftar mandiri lewat **"Buat Akun Baru"** (status `Menunggu Persetujuan` hingga disetujui Pengurus).

---

## 7. Checklist Verifikasi Akhir

- [ ] Tidak ada API key, Service Role Key, atau password hardcoded di `.env.example`, `BuildConfig`, maupun file APK.
- [ ] Workflow `.github/workflows/build-apk.yml` berjalan sukses dan menghasilkan artifact APK.
- [ ] Backend Proxy sudah aktif dan seluruh API key penyedia (Supabase / Firebase / Custom) tersimpan aman hanya di environment server.
- [ ] Menu **Monitor Sync & FCM** menampilkan status terhubung ke proxy (jika memakai cloud) atau Mode Lokal aktif.
- [ ] Akun `admin` sudah diaktifkan dengan password rahasia Anda sendiri.
- [ ] Identitas Halaman Pembuka, Aturan Alokasi Iuran, dan Jadwal Ronda sudah disesuaikan.
- [ ] Uji coba 1 transaksi pembayaran, cek Buku Kas, Rekap Iuran, dan cetak Kwitansi PDF berjalan lancar.
