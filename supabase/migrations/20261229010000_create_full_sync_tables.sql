-- MORPH Supabase Migration: full cross-device sync tables (focus_sessions, calendar_events, reminders)
-- Paste into Supabase Dashboard -> SQL Editor -> Run

create table if not exists public.focus_sessions (
    id text primary key,
    user_id uuid not null references auth.users (id) on delete cascade,
    mode text not null,
    duration_minutes integer not null,
    completed_at bigint not null
);

alter table public.focus_sessions enable row level security;
drop policy if exists "Users can view their own focus sessions" on public.focus_sessions;
drop policy if exists "Users can insert their own focus sessions" on public.focus_sessions;
drop policy if exists "Users can update their own focus sessions" on public.focus_sessions;
drop policy if exists "Users can delete their own focus sessions" on public.focus_sessions;
create policy "Users can view their own focus sessions" on public.focus_sessions for select to authenticated using (auth.uid() = user_id);
create policy "Users can insert their own focus sessions" on public.focus_sessions for insert to authenticated with check (auth.uid() = user_id);
create policy "Users can update their own focus sessions" on public.focus_sessions for update to authenticated using (auth.uid() = user_id) with check (auth.uid() = user_id);
create policy "Users can delete their own focus sessions" on public.focus_sessions for delete to authenticated using (auth.uid() = user_id);
create index if not exists idx_focus_sessions_user_completed on public.focus_sessions (user_id, completed_at desc);

create table if not exists public.calendar_events (
    id text primary key,
    user_id uuid not null references auth.users (id) on delete cascade,
    title text not null,
    description text not null default '',
    date_epoch_day bigint not null,
    start_hour integer not null default 9,
    start_minute integer not null default 0,
    end_hour integer not null default 10,
    end_minute integer not null default 0,
    shade_key text not null default 'silver',
    created_at bigint not null
);

alter table public.calendar_events enable row level security;
drop policy if exists "Users can view their own calendar events" on public.calendar_events;
drop policy if exists "Users can insert their own calendar events" on public.calendar_events;
drop policy if exists "Users can update their own calendar events" on public.calendar_events;
drop policy if exists "Users can delete their own calendar events" on public.calendar_events;
create policy "Users can view their own calendar events" on public.calendar_events for select to authenticated using (auth.uid() = user_id);
create policy "Users can insert their own calendar events" on public.calendar_events for insert to authenticated with check (auth.uid() = user_id);
create policy "Users can update their own calendar events" on public.calendar_events for update to authenticated using (auth.uid() = user_id) with check (auth.uid() = user_id);
create policy "Users can delete their own calendar events" on public.calendar_events for delete to authenticated using (auth.uid() = user_id);
create index if not exists idx_calendar_events_user_date on public.calendar_events (user_id, date_epoch_day asc);

create table if not exists public.reminders (
    id text primary key,
    user_id uuid not null references auth.users (id) on delete cascade,
    title text not null,
    notes text not null default '',
    due_at_millis bigint not null,
    priority text not null default 'MEDIUM',
    category text not null default 'Personal',
    recurrence text not null default 'NONE',
    is_completed boolean not null default false,
    created_at bigint not null
);

alter table public.reminders enable row level security;
drop policy if exists "Users can view their own reminders" on public.reminders;
drop policy if exists "Users can insert their own reminders" on public.reminders;
drop policy if exists "Users can update their own reminders" on public.reminders;
drop policy if exists "Users can delete their own reminders" on public.reminders;
create policy "Users can view their own reminders" on public.reminders for select to authenticated using (auth.uid() = user_id);
create policy "Users can insert their own reminders" on public.reminders for insert to authenticated with check (auth.uid() = user_id);
create policy "Users can update their own reminders" on public.reminders for update to authenticated using (auth.uid() = user_id) with check (auth.uid() = user_id);
create policy "Users can delete their own reminders" on public.reminders for delete to authenticated using (auth.uid() = user_id);
create index if not exists idx_reminders_user_due on public.reminders (user_id, due_at_millis asc);

-- Grant table privileges to authenticated users (RLS still restricts rows per user)
grant select, insert, update, delete on table public.focus_sessions to authenticated;
grant select, insert, update, delete on table public.calendar_events to authenticated;
grant select, insert, update, delete on table public.reminders to authenticated;
