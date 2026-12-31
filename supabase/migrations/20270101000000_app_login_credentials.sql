-- Lets the server check a farmer's PIN/password so an account can be used on a new phone.
-- Only a salted PBKDF2 hash is stored, never the PIN or password itself.
alter table app_users
  add column if not exists credential_kind varchar(16),
  add column if not exists credential_salt varchar(64),
  add column if not exists credential_hash varchar(128);

create index if not exists ix_app_users_phone on app_users (phone);
