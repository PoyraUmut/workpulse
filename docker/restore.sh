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
if [[ ! -s "$BACKUP_DIR/workpulse.dump" || ! -s "$BACKUP_DIR/workpulse.dump.sha256" || ! -f "$BACKUP_DIR/documents.sha256" || ! -d "$BACKUP_DIR/documents" ]]; then
  printf 'Backup is incomplete or missing: %s\n' "$BACKUP_DIR" >&2
  exit 1
fi

if ! (cd "$BACKUP_DIR" && sha256sum --check --status workpulse.dump.sha256); then
  printf '%s\n' "Database backup checksum verification failed; restore aborted." >&2
  exit 1
fi

if ! (
  cd "$BACKUP_DIR"
  cmp -s documents.sha256 <(find documents -type f -print0 | sort -z | xargs -0 -r sha256sum)
); then
  printf '%s\n' "Document backup file set does not match its checksum manifest; restore aborted." >&2
  exit 1
fi

if [[ -s "$BACKUP_DIR/documents.sha256" ]] && ! (cd "$BACKUP_DIR" && sha256sum --check --status documents.sha256); then
  printf '%s\n' "Document backup checksum verification failed; restore aborted." >&2
  exit 1
fi

if [[ ! -f .env ]]; then
  printf '%s\n' "Missing root .env file." >&2
  exit 1
fi

set -a
. ./.env
set +a

: "${S3_ENDPOINT:?S3_ENDPOINT is required in .env}"
: "${S3_BUCKET:?S3_BUCKET is required in .env}"
: "${S3_ACCESS_KEY_ID:?S3_ACCESS_KEY_ID is required in .env}"
: "${S3_SECRET_ACCESS_KEY:?S3_SECRET_ACCESS_KEY is required in .env}"
command -v aws >/dev/null 2>&1 || { printf '%s\n' "AWS CLI v2 is required on the host for object-store restore." >&2; exit 1; }

export AWS_ACCESS_KEY_ID="$S3_ACCESS_KEY_ID"
export AWS_SECRET_ACCESS_KEY="$S3_SECRET_ACCESS_KEY"
export AWS_DEFAULT_REGION="${S3_REGION:-auto}"
export AWS_EC2_METADATA_DISABLED=true
export AWS_REQUEST_CHECKSUM_CALCULATION=when_required
export AWS_RESPONSE_CHECKSUM_VALIDATION=when_required

printf 'WARNING: this replaces the current WorkPulse database and document objects with backup %s.\n' "$BACKUP_TIMESTAMP"
read -r -p 'Type RESTORE to continue: ' CONFIRMATION
if [[ "$CONFIRMATION" != "RESTORE" ]]; then
  printf '%s\n' "Restore cancelled."
  exit 1
fi

COMPOSE=(docker compose --env-file .env -f docker/docker-compose.yml)
"${COMPOSE[@]}" stop app
"${COMPOSE[@]}" exec -T postgres sh -c 'pg_restore -U "$POSTGRES_USER" -d "$POSTGRES_DB" --clean --if-exists --no-owner' < "$BACKUP_DIR/workpulse.dump"
aws s3 sync "$BACKUP_DIR/documents" "s3://$S3_BUCKET" --endpoint-url "$S3_ENDPOINT" --delete --only-show-errors
"${COMPOSE[@]}" up -d app

printf 'Restore completed from: %s\n' "$BACKUP_DIR"
