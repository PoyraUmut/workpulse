#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if [[ ! -f .env ]]; then
  printf '%s\n' "Missing root .env file. Copy .env.example and configure production secrets first." >&2
  exit 1
fi

umask 077
BACKUP_TIMESTAMP="$(date -u +%Y%m%dT%H%M%SZ)"
BACKUP_DIR="$ROOT_DIR/backups/$BACKUP_TIMESTAMP"
mkdir -p "$BACKUP_DIR"

COMPOSE=(docker compose --env-file .env -f docker/docker-compose.yml)

"${COMPOSE[@]}" exec -T postgres sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc' > "$BACKUP_DIR/workpulse.dump"
"${COMPOSE[@]}" run --rm --no-deps -e "BACKUP_TIMESTAMP=$BACKUP_TIMESTAMP" --entrypoint /bin/sh minio-init -c 'mc alias set local http://minio:9000 "$MINIO_ROOT_USER" "$MINIO_ROOT_PASSWORD" && mc mirror --overwrite local/workpulse-documents "/backups/$BACKUP_TIMESTAMP/documents"'

if [[ ! -s "$BACKUP_DIR/workpulse.dump" ]]; then
  printf '%s\n' "Database backup is empty; backup is considered failed." >&2
  exit 1
fi

sha256sum "$BACKUP_DIR/workpulse.dump" > "$BACKUP_DIR/workpulse.dump.sha256"

printf 'Backup completed: %s\n' "$BACKUP_DIR"
