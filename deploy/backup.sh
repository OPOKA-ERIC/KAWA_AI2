#!/usr/bin/env bash
# Nightly logical backup of the KawaAI database. Keeps 14 days.
# Cron example (as the deploy user):  30 2 * * * /opt/kawaai/KAWA_AI2/deploy/backup.sh
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p backups
stamp=$(date -u +%Y%m%dT%H%M%SZ)
docker compose exec -T db pg_dump -U kawaai -d kawaai --format=custom > "backups/kawaai-${stamp}.dump"
find backups -name 'kawaai-*.dump' -mtime +14 -delete
echo "backup written: backups/kawaai-${stamp}.dump"
