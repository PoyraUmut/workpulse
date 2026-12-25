#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

BACKUP_TIMESTAMP="${1:-}"
if [[ ! "$BACKUP_TIMESTAMP" =~ ^[0-9]{8}T[0-9]{6}Z$ ]]; then
  printf '%s\n' "Usage: bash docker/restore.sh YYYYMMDDTHHMMSSZ" >&2
  exit 1
fi

BACKUP_DIR="$ROOT_DIR/backups/$BACKUP_TIMESTAMP"
if [[ ! -s "$BACKUP_DIR/workpulse.dump" || ! -s "$BACKUP_DIR/workpulse.dump.sha256" || ! -d "$BACKUP_DIR/documents" ]]; then
  printf 'Backup is incomplete or missing: %s\n' "$BACKUP_DIR" >&2
  exit 1
fi

if ! (cd "$BACKUP_DIR" && sha256sum --check --status workpulse.dump.sha256); then
  printf '%s\n' "Database backup checksum verification failed; restore aborted." >&2
  exit 1
fi

if [[ ! -f .env ]]; then
  printf '%s\n' "Missing root .env file." >&2
  exit 1
fi

printf 'WARNING: this replaces the current WorkPulse database and document objects with backup %s.\n' "$BACKUP_TIMESTAMP"
read -r -p 'Type RESTORE to continue: ' CONFIRMATION
if [[ "$CONFIRMATION" != "RESTORE" ]]; then
  printf '%s\n' "Restore cancelled."
  exit 1
fi

COMPOSE=(docker compose --env-file .env -f docker/docker-compose.yml)
"${COMPOSE[@]}" stop app
"${COMPOSE[@]}" exec -T postgres sh -c 'pg_restore -U "$POSTGRES_USER" -d "$POSTGRES_DB" --clean --if-exists --no-owner' < "$BACKUP_DIR/workpulse.dump"
"${COMPOSE[@]}" run --rm --no-deps --entrypoint /bin/sh minio-init -c 'mc alias set local http://minio:9000 "$MINIO_ROOT_USER" "$MINIO_ROOT_PASSWORD" && mc mirror --overwrite --remove "/backups/'"$BACKUP_TIMESTAMP"'/documents" local/workpulse-documents'
"${COMPOSE[@]}" up -d app

printf 'Restore completed from: %s\n' "$BACKUP_DIR"
