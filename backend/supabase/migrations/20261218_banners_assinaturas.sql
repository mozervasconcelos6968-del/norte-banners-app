-- Norte Banners: assinaturas com ativação automática (Pix Asaas).
create table if not exists public.banners_assinaturas (
  device_id text primary key,
  premium_until timestamptz,
  plano text,
  payment_id text,
  updated_at timestamptz not null default now()
);
alter table public.banners_assinaturas enable row level security;
-- Sem políticas públicas: só a Edge Function (service_role) acessa.
