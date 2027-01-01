-- Remote Announcements & In-App Update Config for MORPH
-- Allows pushing custom or prebuilt notifications (filtered by country/timezone)
-- and showing an in-app "Update available" banner with zero future app updates.

create table if not exists public.app_config (
  id integer primary key default 1 check (id = 1),
  latest_version text not null default '0.1.0',
  update_url text not null default 'https://morphnotetaker.vercel.app/#download',
  update_notes text not null default 'Performance improvements and new features.',
  updated_at timestamptz not null default now()
);

insert into public.app_config (id, latest_version, update_url, update_notes)
values (1, '0.1.0', 'https://morphnotetaker.vercel.app/#download', 'Performance improvements and new features.')
on conflict (id) do nothing;

alter table public.app_config enable row level security;
grant usage on schema public to anon, authenticated;
grant select on table public.app_config to anon, authenticated;

drop policy if exists "Anyone can read app config" on public.app_config;
create policy "Anyone can read app config"
  on public.app_config for select
  to anon, authenticated
  using (true);

create table if not exists public.announcements (
  id text primary key,
  title text not null,
  body text not null,
  category text not null default 'custom',
  target_country text,
  target_timezone text,
  is_active boolean not null default true,
  expires_at timestamptz,
  created_at timestamptz not null default now()
);

alter table public.announcements enable row level security;
grant select on table public.announcements to anon, authenticated;

drop policy if exists "Anyone can read active announcements" on public.announcements;
create policy "Anyone can read active announcements"
  on public.announcements for select
  to anon, authenticated
  using (is_active = true);

-- Prebuilt evergreen starter templates (only active=true ones are delivered)
insert into public.announcements (id, title, body, category, target_country, target_timezone, is_active)
values
  (
    'day1-reset-2027',
    'Day 1 · Start quiet',
    'One clear note and one 25-minute focus session can reshape the whole day. Open MORPH when you are ready.',
    'prebuilt',
    null,
    null,
    true
  ),
  (
    'tpl-morning-focus',
    'Morning reset',
    'Before scrolling, write down one priority that actually matters today.',
    'prebuilt',
    'IN',
    'Asia/Kolkata',
    false
  ),
  (
    'tpl-evening-reflection',
    'Close the loop',
    'Take 30 seconds tonight to capture one win from today.',
    'prebuilt',
    null,
    null,
    false
  )
on conflict (id) do nothing;
