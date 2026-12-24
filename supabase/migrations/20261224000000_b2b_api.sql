-- KawaAI partner API: schema for API clients, keys, analyses, usage and feedback.
-- Mirrors backend/app/db.py. Forward-only: add a new migration rather than editing this file.

create table if not exists public.api_clients (
    id            text primary key,
    name          text not null,
    organisation  text not null,
    status        text not null default 'active' check (status in ('active', 'suspended')),
    created_at    timestamptz not null default now()
);

create table if not exists public.api_keys (
    id          text primary key,
    client_id   text not null references public.api_clients(id) on delete cascade,
    key_prefix  text not null,
    key_hash    text not null unique,        -- SHA-256 of the plaintext key; plaintext is never stored
    created_at  timestamptz not null default now(),
    revoked_at  timestamptz
);
create index if not exists api_keys_client_idx on public.api_keys(client_id);

create table if not exists public.analyses (
    id                  text primary key,    -- e.g. KWA-1A2B3C4D
    client_id           text not null references public.api_clients(id) on delete cascade,
    request_id          text not null,       -- partner idempotency key
    external_farmer_id  text,
    external_plot_id    text,
    crop                text not null default 'coffee',
    language            text not null,
    detected_condition  text not null,
    confidence          double precision not null,
    confidence_band     text not null check (confidence_band in ('HIGH', 'MODERATE', 'INCONCLUSIVE')),
    model_version       text not null,
    created_at          timestamptz not null default now(),
    constraint analyses_request_unique unique (client_id, request_id)
);
create index if not exists analyses_client_idx on public.analyses(client_id);

create table if not exists public.usage_events (
    id           bigint generated always as identity primary key,
    client_id    text not null references public.api_clients(id) on delete cascade,
    endpoint     text not null,
    status_code  integer not null,
    created_at   timestamptz not null default now()
);
create index if not exists usage_events_client_time_idx on public.usage_events(client_id, created_at);

-- Learning loop. Rows are used for training only when verified = true AND consent_training = true.
create table if not exists public.feedback (
    id                  text primary key,
    analysis_id         text not null references public.analyses(id) on delete cascade,
    client_id           text not null references public.api_clients(id) on delete cascade,
    reported_condition  text not null,
    consent_training    boolean not null default false,
    verified            boolean not null default false,
    verified_condition  text,
    created_at          timestamptz not null default now()
);
create index if not exists feedback_analysis_idx on public.feedback(analysis_id);

-- Partner data is reachable only through the backend, which uses the service role.
-- RLS is on with no policies, so the anon and authenticated roles see nothing.
alter table public.api_clients  enable row level security;
alter table public.api_keys     enable row level security;
alter table public.analyses     enable row level security;
alter table public.usage_events enable row level security;
alter table public.feedback     enable row level security;
