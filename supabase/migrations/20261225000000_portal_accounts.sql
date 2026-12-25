-- Developer portal accounts: sign-up, sign-in sessions, and named API keys per system or person.
-- Mirrors backend/app/db.py. Forward-only.

alter table public.api_keys add column if not exists name text not null default 'Default key';
alter table public.api_keys add column if not exists last_used_at timestamptz;

create table if not exists public.developer_users (
    id             text primary key,
    email          text not null unique,        -- stored lowercase
    password_hash  text not null,               -- pbkdf2_sha256$iterations$salt$digest
    name           text not null,
    client_id      text not null references public.api_clients(id) on delete cascade,
    created_at     timestamptz not null default now()
);
create index if not exists developer_users_client_idx on public.developer_users(client_id);

create table if not exists public.portal_sessions (
    token_hash  text primary key,               -- SHA-256 of the session cookie; the cookie itself is never stored
    user_id     text not null references public.developer_users(id) on delete cascade,
    created_at  timestamptz not null default now(),
    expires_at  timestamptz not null
);
create index if not exists portal_sessions_user_idx on public.portal_sessions(user_id);

alter table public.developer_users enable row level security;
alter table public.portal_sessions enable row level security;
