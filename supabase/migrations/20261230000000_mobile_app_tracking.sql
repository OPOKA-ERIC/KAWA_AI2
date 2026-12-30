-- Mobile app online-mode tracking: users, farm profiles, scans, and event audit log.
-- The Android app syncs to these tables when online (via backend). RLS protects per-user rows
-- when accessed with a Supabase JWT; the backend uses the service role / direct DB connection.

create table if not exists public.app_users (
    id              text primary key,                  -- device/app user id
    phone           text not null,
    full_name       text not null default '',
    district        text not null default '',
    farm_size_acres double precision not null default 0,
    coffee_variety  text not null default '',
    language        text not null default 'English',
    created_at      timestamptz not null default now(),
    updated_at      timestamptz not null default now(),
    last_seen_at    timestamptz not null default now()
);
create index if not exists app_users_phone_idx on public.app_users(phone);

create table if not exists public.farm_profiles (
    user_id         text primary key references public.app_users(id) on delete cascade,
    full_name       text not null default '',
    phone           text not null default '',
    district        text not null default '',
    farm_size_acres double precision not null default 0,
    coffee_variety  text not null default '',
    crop_stage      text not null default '',
    alerts_enabled  boolean not null default true,
    updated_at      timestamptz not null default now()
);

create table if not exists public.scan_records (
    id               text primary key,                 -- client-generated scan id
    user_id          text not null references public.app_users(id) on delete cascade,
    image_ref        text,                             -- local uri or storage path
    predicted_class  text not null,
    display_name     text not null default '',
    confidence       double precision not null,
    confidence_band  text not null,
    explanation      text not null default '',
    top_k            jsonb not null default '[]'::jsonb,
    symptoms         jsonb not null default '[]'::jsonb,
    crop_stage       text,
    model_version    text not null default '',
    status           text not null default 'COMPLETED',
    source           text not null default 'device',   -- device | online_second_opinion
    created_at       timestamptz not null default now()
);
create index if not exists scan_records_user_idx on public.scan_records(user_id, created_at desc);

create table if not exists public.app_events (
    id          bigint generated always as identity primary key,
    user_id     text references public.app_users(id) on delete set null,
    event_type  text not null,
    payload     jsonb not null default '{}'::jsonb,
    created_at  timestamptz not null default now()
);
create index if not exists app_events_user_idx on public.app_events(user_id, created_at desc);
create index if not exists app_events_type_idx on public.app_events(event_type, created_at desc);

-- RLS: locked down by default. Backend/service role bypasses RLS.
-- If Supabase Auth is later added, replace policies to use auth.uid().
alter table public.app_users     enable row level security;
alter table public.farm_profiles enable row level security;
alter table public.scan_records  enable row level security;
alter table public.app_events    enable row level security;

-- Storage (manual step in Supabase dashboard):
--   create private bucket leaf-images; policy: users read/write own folder {auth.uid()}/*.
