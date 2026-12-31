-- MORPH Website Migration: download_leads table + private releases Storage bucket policy
-- Paste into Supabase Dashboard -> SQL Editor -> Run

create table if not exists public.download_leads (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null unique references auth.users (id) on delete cascade,
    full_name text not null default '',
    email text not null,
    app_version text not null default '0.1.0',
    download_count integer not null default 0,
    created_at timestamptz not null default now(),
    last_downloaded_at timestamptz
);

alter table public.download_leads enable row level security;

drop policy if exists "Users can view their own lead record" on public.download_leads;
drop policy if exists "Users can insert their own lead record" on public.download_leads;
drop policy if exists "Users can update their own lead record" on public.download_leads;

create policy "Users can view their own lead record"
    on public.download_leads for select
    to authenticated
    using (auth.uid() = user_id);

create policy "Users can insert their own lead record"
    on public.download_leads for insert
    to authenticated
    with check (auth.uid() = user_id);

create policy "Users can update their own lead record"
    on public.download_leads for update
    to authenticated
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

grant usage on schema public to authenticated;
grant select, insert, update on table public.download_leads to authenticated;

-- Private storage bucket for APK releases (signed-in users only)
insert into storage.buckets (id, name, public)
values ('releases', 'releases', false)
on conflict (id) do nothing;

drop policy if exists "Authenticated users can download releases" on storage.objects;
create policy "Authenticated users can download releases"
    on storage.objects for select
    to authenticated
    using (bucket_id = 'releases');
