-- MORPH Supabase Migration: notes table with Row Level Security (RLS)
-- Paste this into Supabase Dashboard -> SQL Editor -> Run

create table if not exists public.notes (
    id text primary key,
    user_id uuid not null references auth.users (id) on delete cascade,
    title text not null default '',
    content text not null default '',
    folder text not null default 'General',
    tags text not null default '',
    tint_key text not null default 'glass',
    is_pinned boolean not null default false,
    is_favorite boolean not null default false,
    is_archived boolean not null default false,
    created_at bigint not null,
    updated_at bigint not null
);

-- Enable Row Level Security so users can ONLY access their own notes
alter table public.notes enable row level security;

create policy "Users can view their own notes"
    on public.notes for select
    to authenticated
    using (auth.uid() = user_id);

create policy "Users can insert their own notes"
    on public.notes for insert
    to authenticated
    with check (auth.uid() = user_id);

create policy "Users can update their own notes"
    on public.notes for update
    to authenticated
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

create policy "Users can delete their own notes"
    on public.notes for delete
    to authenticated
    using (auth.uid() = user_id);

-- Index for fast per-user sorting
create index if not exists idx_notes_user_updated
    on public.notes (user_id, updated_at desc);

-- Grant table privileges to authenticated users (RLS still restricts rows per user)
grant select, insert, update, delete on table public.notes to authenticated;
