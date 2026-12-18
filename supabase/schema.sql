-- ============================================================================
-- Sistem Warga Digital - Skema PostgreSQL Supabase & Kebijakan RLS
-- Selaras 1:1 dengan seluruh entitas aplikasi Android Native
-- ============================================================================

create extension if not exists "uuid-ossp";

create table if not exists public.residents (
  id text primary key,
  auth_user_id uuid unique,
  username text unique,
  name text not null,
  email text,
  phone text,
  address text not null,
  house_number text default '',
  role text not null default 'Warga',
  roles jsonb not null default '["Warga"]'::jsonb,
  status text not null default 'Aktif',
  pin_hash text default '',
  photo_url text default '',
  family_members jsonb not null default '[]'::jsonb,
  billing_multiplier integer not null default 1,
  custom_bill_amount bigint,
  exempt_from_patrol boolean not null default false,
  exempt_from_jimpitan boolean not null default false,
  exempt_from_incidental boolean not null default false,
  fee_allocation text,
  fee_allocation_history jsonb not null default '[]'::jsonb,
  points integer not null default 0,
  fcm_token text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.bill_templates (
  id text primary key,
  title text not null,
  description text default '',
  type text not null, -- monthly, incidental, once, installment, fine
  obligation_type text not null default 'Wajib',
  amount bigint not null default 0,
  installment_count integer not null default 1,
  target_fund text not null default 'Kas gang',
  icon_name text default 'Receipt',
  due_date text default '',
  show_on_dashboard boolean not null default false,
  is_gathering_savings boolean not null default false,
  target_resident_ids jsonb not null default '[]'::jsonb,
  active boolean not null default true,
  created_at timestamptz not null default now()
);

create table if not exists public.payments (
  id text primary key,
  resident_id text not null references public.residents(id) on delete cascade,
  resident_name text not null,
  bill_template_id text,
  title text not null,
  period text default '', -- YYYY-MM
  payment_date text not null, -- YYYY-MM-DD
  amount bigint not null,
  expected_amount bigint not null default 0,
  type text not null, -- monthly, incidental, once, installment, fine, donation, gathering
  target_fund text not null default 'Kas gang',
  status text not null default 'Belum Divalidasi', -- Lunas, Belum Divalidasi, Ditolak
  method text not null default 'Transfer',
  proof_url text default '',
  notes text default '',
  is_anonymous boolean not null default false,
  installment_number integer,
  custom_fee_split jsonb,
  gathering_choice text, -- ikut, tidak_ikut
  gathering_handling text, -- refund_100, alihkan_iuran, bebas_sisa
  validated_by text,
  validated_at timestamptz,
  created_at timestamptz not null default now()
);

create table if not exists public.cash_flow (
  id text primary key,
  date text not null, -- YYYY-MM-DD
  type text not null, -- income, expense
  category text not null,
  description text not null,
  amount bigint not null,
  target_fund text not null default 'Kas gang',
  source_id text,
  source_type text default 'manual', -- payment, expense, jimpitan, manual, historical
  resident_id text,
  resident_name text,
  created_by text,
  created_at timestamptz not null default now()
);

create table if not exists public.historical_financials (
  id text primary key,
  period text not null,
  target_fund text not null,
  opening_balance bigint not null default 0,
  total_income bigint not null default 0,
  total_expense bigint not null default 0,
  closing_balance bigint not null default 0,
  notes text default '',
  created_at timestamptz not null default now()
);

create table if not exists public.expenses (
  id text primary key,
  title text not null,
  description text default '',
  category text not null,
  amount bigint not null,
  date text not null,
  target_fund text not null default 'Kas gang',
  receipt_url text default '',
  status text not null default 'Menunggu Persetujuan',
  requested_by text not null,
  approved_by text,
  approved_at timestamptz,
  rejection_reason text,
  created_at timestamptz not null default now()
);

create table if not exists public.budget_items (
  id text primary key,
  period text not null,
  type text not null, -- income, expense
  category text not null,
  title text not null,
  planned_amount bigint not null default 0,
  target_fund text not null default 'Kas gang',
  status text not null default 'draft', -- draft, approved, revised
  sub_items jsonb not null default '[]'::jsonb,
  notes text default '',
  created_at timestamptz not null default now()
);

create table if not exists public.work_programs (
  id text primary key,
  tenure_period text not null,
  title text not null,
  description text default '',
  pic text default '',
  target_fund text not null default 'Kas gang',
  planned_budget bigint not null default 0,
  actual_budget bigint not null default 0,
  weekly_schedule jsonb not null default '{}'::jsonb,
  shift_reasons jsonb not null default '[]'::jsonb,
  status text not null default 'Direncanakan',
  created_at timestamptz not null default now()
);

create table if not exists public.patrol_groups (
  id text primary key,
  name text not null, -- Regu A..D
  leader_id text,
  member_ids jsonb not null default '[]'::jsonb,
  schedule_day text default ''
);

create table if not exists public.patrol_schedule (
  id text primary key,
  date text not null, -- YYYY-MM-DD
  group_id text not null,
  group_name text not null,
  week_of_month integer not null default 1,
  attendances jsonb not null default '{}'::jsonb, -- residentId -> Hadir/Izin/Alpha/Belum Dikonfirmasi
  volunteer_ids jsonb not null default '[]'::jsonb,
  notes text default '',
  created_at timestamptz not null default now()
);

create table if not exists public.jimpitan_history (
  id text primary key,
  date text not null, -- YYYY-MM-DD
  resident_id text not null,
  resident_name text not null,
  amount bigint not null default 0,
  stars integer not null default 0,
  collector_id text,
  collector_name text,
  entry_mode text not null default 'direct', -- direct, susulan, monthly_advance
  period text not null, -- YYYY-MM
  notes text default '',
  created_at timestamptz not null default now()
);

create table if not exists public.refund_requests (
  id text primary key,
  resident_id text not null,
  resident_name text not null,
  schedule_id text not null,
  date text not null,
  amount bigint not null,
  reason text default '',
  status text not null default 'Menunggu',
  reviewed_by text,
  created_at timestamptz not null default now()
);

create table if not exists public.participations (
  id text primary key,
  resident_id text not null,
  resident_name text not null,
  activity_type text not null,
  points_awarded integer not null default 0,
  date text not null,
  notes text default '',
  created_at timestamptz not null default now()
);

create table if not exists public.announcements (
  id text primary key,
  title text not null,
  content text not null,
  category text not null default 'Umum',
  priority text not null default 'Normal',
  author_name text not null,
  acknowledged_by jsonb not null default '[]'::jsonb,
  pinned boolean not null default false,
  created_at timestamptz not null default now()
);

create table if not exists public.events (
  id text primary key,
  title text not null,
  description text default '',
  date text not null,
  time text default '',
  location text default '',
  rsvp_map jsonb not null default '{}'::jsonb,
  minutes text default '',
  created_by text,
  created_at timestamptz not null default now()
);

create table if not exists public.polls (
  id text primary key,
  question text not null,
  description text default '',
  end_date text not null,
  is_tiered boolean not null default false,
  options jsonb not null default '[]'::jsonb,
  follow_up_options jsonb not null default '[]'::jsonb,
  votes jsonb not null default '{}'::jsonb,
  follow_up_votes jsonb not null default '{}'::jsonb,
  active boolean not null default true,
  created_at timestamptz not null default now()
);

create table if not exists public.elections (
  id text primary key,
  title text not null,
  tenure_period text not null,
  phase text not null default 'Nominasi', -- Nominasi, Kampanye, Voting, Selesai
  positions jsonb not null default '["Ketua Gang","Bendahara"]'::jsonb,
  votes jsonb not null default '{}'::jsonb,
  sk_number text default '',
  winners jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);

create table if not exists public.nominations (
  id text primary key,
  election_id text not null references public.elections(id) on delete cascade,
  resident_id text not null,
  resident_name text not null,
  position text not null,
  status text not null default 'Menunggu', -- Menunggu, Diterima, Ditolak
  vision text default '',
  mission text default '',
  rejection_fine_issued boolean not null default false,
  created_at timestamptz not null default now()
);

create table if not exists public.leadership_history (
  id text primary key,
  tenure_period text not null,
  resident_id text,
  resident_name text not null,
  role_title text not null,
  sk_number text default '',
  notes text default '',
  created_at timestamptz not null default now()
);

create table if not exists public.suggestions (
  id text primary key,
  resident_id text not null,
  resident_name text not null,
  category text not null,
  title text not null,
  description text not null,
  status text not null default 'Terkirim', -- Terkirim, Diproses, Selesai, Ditolak
  replies jsonb not null default '[]'::jsonb,
  created_at timestamptz not null default now()
);

create table if not exists public.letter_requests (
  id text primary key,
  resident_id text not null,
  resident_name text not null,
  letter_type text not null, -- KTP, KK, Domisili, SKTM, Nikah, Lainnya
  purpose text not null,
  letter_number text default '',
  status text not null default 'Menunggu Ketua Gang',
  gang_approved_by text,
  rt_approved_by text,
  rw_approved_by text,
  rejection_reason text,
  created_at timestamptz not null default now()
);

create table if not exists public.guest_reports (
  id text primary key,
  resident_id text not null,
  resident_name text not null,
  guest_name text not null,
  guest_count integer not null default 1,
  vehicle_plate text default '',
  purpose text default '',
  visit_date text not null,
  status text not null default 'Menunggu',
  created_at timestamptz not null default now()
);

create table if not exists public.security_reports (
  id text primary key,
  reporter_id text not null,
  reporter_name text not null,
  title text not null,
  description text not null,
  urgency text not null default 'Sedang', -- Rendah, Sedang, Tinggi, Kritis
  photo_url text default '',
  status text not null default 'Dilaporkan',
  handled_by text,
  created_at timestamptz not null default now()
);

create table if not exists public.assets (
  id text primary key,
  name text not null,
  category text not null,
  quantity integer not null default 1,
  condition text not null default 'Baik', -- Baik, Perlu Perbaikan, Rusak
  borrowable boolean not null default true,
  location text default '',
  notes text default '',
  created_at timestamptz not null default now()
);

create table if not exists public.bookings (
  id text primary key,
  asset_id text not null,
  asset_name text not null,
  resident_id text not null,
  resident_name text not null,
  start_date text not null,
  end_date text not null,
  quantity integer not null default 1,
  purpose text default '',
  status text not null default 'Menunggu',
  approved_by text,
  created_at timestamptz not null default now()
);

create table if not exists public.home_monitoring_requests (
  id text primary key,
  resident_id text not null,
  resident_name text not null,
  address text not null,
  start_date text not null,
  end_date text not null,
  emergency_phone text default '',
  notes text default '',
  status text not null default 'Aktif',
  created_at timestamptz not null default now()
);

create table if not exists public.waste_categories (
  id text primary key,
  name text not null,
  unit text not null default 'kg', -- kg, pcs, liter
  points_per_unit integer not null default 10,
  price_per_unit bigint not null default 1000
);

create table if not exists public.waste_deposits (
  id text primary key,
  resident_id text not null,
  resident_name text not null,
  category_id text not null,
  category_name text not null,
  quantity double precision not null,
  unit text not null,
  points_earned integer not null default 0,
  estimated_value bigint not null default 0,
  status text not null default 'Menunggu Konfirmasi',
  confirmed_by text,
  created_at timestamptz not null default now()
);

create table if not exists public.fundraising_campaigns (
  id text primary key,
  title text not null,
  description text default '',
  target_amount bigint not null,
  collected_amount bigint not null default 0,
  target_fund text not null default 'Dana Donasi',
  active boolean not null default true,
  end_date text default '',
  created_at timestamptz not null default now()
);

create table if not exists public.donations (
  id text primary key,
  campaign_id text,
  resident_id text not null,
  resident_name text not null,
  amount bigint not null,
  is_anonymous boolean not null default false,
  status text not null default 'Lunas',
  created_at timestamptz not null default now()
);

create table if not exists public.emergency_contacts (
  id text primary key,
  name text not null,
  category text not null,
  phone text not null,
  description text default ''
);

create table if not exists public.panic_alerts (
  id text primary key,
  resident_id text not null,
  resident_name text not null,
  address text not null,
  category text not null, -- Robbery, Fire, Medical, Other
  latitude double precision,
  longitude double precision,
  status text not null default 'Aktif', -- Aktif, Ditangani, Selesai
  responded_by text,
  created_at timestamptz not null default now()
);

create table if not exists public.private_messages (
  id text primary key,
  sender_id text not null,
  sender_name text not null,
  receiver_id text not null,
  receiver_name text not null,
  subject text default '',
  body text not null,
  is_read boolean not null default false,
  created_at timestamptz not null default now()
);

create table if not exists public.notifications (
  id text primary key,
  resident_id text not null,
  title text not null,
  body text not null,
  channel text not null default 'Umum',
  is_read boolean not null default false,
  reference_id text,
  created_at timestamptz not null default now()
);

create table if not exists public.audit_logs (
  id text primary key,
  actor_id text not null,
  actor_name text not null,
  action text not null, -- CREATE, UPDATE, DELETE, VALIDATE, APPROVE, REJECT
  entity_type text not null,
  entity_id text not null,
  summary text not null,
  created_at timestamptz not null default now()
);

create table if not exists public.app_settings (
  id text primary key default 'singleton',
  cluster_name text not null default 'Cluster Harmoni Digital',
  rt_number text not null default '04',
  rw_number text not null default '09',
  kelurahan text not null default 'Sukamaju',
  kecamatan text not null default 'Cilodong',
  city text not null default 'Depok',
  payment_settings jsonb not null default '{}'::jsonb,
  fee_allocation_settings jsonb not null default '{}'::jsonb,
  letter_header_settings jsonb not null default '{}'::jsonb,
  feature_toggles jsonb not null default '{}'::jsonb,
  gate_settings jsonb not null default '{}'::jsonb,
  gamification_settings jsonb not null default '{}'::jsonb,
  splash_screen_settings jsonb not null default '{}'::jsonb,
  patrol_info_settings jsonb not null default '{}'::jsonb,
  tenure_period text not null default '2025-2028',
  license_tier text not null default 'pro',
  theme_accent text not null default 'green',
  delegated_admin_id text,
  updated_at timestamptz not null default now()
);

-- Helper RLS function
create or replace function public.current_resident_role()
returns text language sql stable security definer as $$
  select coalesce((select role from public.residents where auth_user_id = auth.uid() limit 1), 'Warga');
$$;

create or replace function public.current_resident_id()
returns text language sql stable security definer as $$
  select coalesce((select id from public.residents where auth_user_id = auth.uid() limit 1), '');
$$;

-- Enable RLS on core tables
alter table public.residents enable row level security;
alter table public.payments enable row level security;
alter table public.cash_flow enable row level security;
alter table public.expenses enable row level security;
alter table public.panic_alerts enable row level security;
alter table public.private_messages enable row level security;
alter table public.notifications enable row level security;
alter table public.audit_logs enable row level security;
alter table public.app_settings enable row level security;

create policy "Authenticated read residents" on public.residents
  for select to authenticated using (true);

create policy "Management or self update residents" on public.residents
  for update to authenticated
  using (auth_user_id = auth.uid() or public.current_resident_role() in ('Admin','Ketua Gang','Bendahara'))
  with check (auth_user_id = auth.uid() or public.current_resident_role() in ('Admin','Ketua Gang','Bendahara'));

create policy "Read payments" on public.payments
  for select to authenticated
  using (resident_id = public.current_resident_id() or public.current_resident_role() in ('Admin','Ketua Gang','Bendahara','Ketua RT','Ketua RW','Auditor'));

create policy "Insert own payment" on public.payments
  for insert to authenticated
  with check (resident_id = public.current_resident_id() or public.current_resident_role() in ('Admin','Ketua Gang','Bendahara'));

create policy "Validate payments management" on public.payments
  for update to authenticated
  using (public.current_resident_role() in ('Admin','Ketua Gang','Bendahara'));

create policy "Read cash flow" on public.cash_flow
  for select to authenticated using (true);

create policy "Write cash flow management" on public.cash_flow
  for all to authenticated
  using (public.current_resident_role() in ('Admin','Ketua Gang','Bendahara'));

create policy "Read private messages" on public.private_messages
  for select to authenticated
  using (sender_id = public.current_resident_id() or receiver_id = public.current_resident_id());

create policy "Send private messages" on public.private_messages
  for insert to authenticated
  with check (sender_id = public.current_resident_id());

create policy "Read notifications" on public.notifications
  for select to authenticated
  using (resident_id = public.current_resident_id());

create policy "Read panic alerts" on public.panic_alerts
  for select to authenticated using (true);

create policy "Trigger panic alert" on public.panic_alerts
  for insert to authenticated
  with check (resident_id = public.current_resident_id());

create policy "Read app settings" on public.app_settings
  for select to authenticated using (true);

create policy "Update app settings admin" on public.app_settings
  for update to authenticated
  using (public.current_resident_role() in ('Admin','Ketua Gang','Bendahara'));

-- Enable Realtime publication
alter publication supabase_realtime add table
  public.payments,
  public.cash_flow,
  public.patrol_schedule,
  public.jimpitan_history,
  public.announcements,
  public.panic_alerts,
  public.private_messages,
  public.notifications,
  public.residents;
