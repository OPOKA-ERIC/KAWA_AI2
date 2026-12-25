#!/usr/bin/env bash
# Apply every migration in supabase/migrations in filename order.
# Safe to re-run: the migrations use IF NOT EXISTS.
set -euo pipefail
cd "$(dirname "$0")"
for f in ../supabase/migrations/*.sql; do
  echo "applying $(basename "$f")"
  docker compose exec -T db psql -v ON_ERROR_STOP=1 -q -U kawaai -d kawaai < "$f"
done
echo "migrations complete"
