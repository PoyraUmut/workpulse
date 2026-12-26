#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if [[ ! -f .env ]]; then
  printf '%s\n' "Missing root .env file. Copy .env.example and configure production secrets first." >&2
  exit 1
fi

set -a
. ./.env
set +a

: "${S3_ENDPOINT:?S3_ENDPOINT is required in .env}"
: "${S3_BUCKET:?S3_BUCKET is required in .env}"
: "${S3_ACCESS_KEY_ID:?S3_ACCESS_KEY_ID is required in .env}"
: "${S3_SECRET_ACCESS_KEY:?S3_SECRET_ACCESS_KEY is required in .env}"
: "${BACKUP_ENCRYPTION_PASSPHRASE:?BACKUP_ENCRYPTION_PASSPHRASE is required in .env}"

command -v aws >/dev/null 2>&1 || { printf '%s\n' "AWS CLI v2 is required on the host for object-store backups." >&2; exit 1; }
command -v gpg >/dev/null 2>&1 || { printf '%s\n' "GnuPG is required on the host for encrypted backups." >&2; exit 1; }
command -v flock >/dev/null 2>&1 || { printf '%s\n' "flock is required to prevent concurrent backup/restore operations." >&2; exit 1; }

mkdir -p "$ROOT_DIR/backups"
exec 9>"$ROOT_DIR/backups/.workpulse-operations.lock"
if ! flock -n 9; then
  printf '%s\n' "Another WorkPulse backup or restore operation is already running." >&2
  exit 1
fi

export AWS_ACCESS_KEY_ID="$S3_ACCESS_KEY_ID"
export AWS_SECRET_ACCESS_KEY="$S3_SECRET_ACCESS_KEY"
export AWS_DEFAULT_REGION="${S3_REGION:-auto}"
export AWS_EC2_METADATA_DISABLED=true
export AWS_REQUEST_CHECKSUM_CALCULATION=when_required
export AWS_RESPONSE_CHECKSUM_VALIDATION=when_required

umask 077
BACKUP_TIMESTAMP="$(date -u +%Y%m%dT%H%M%SZ)"
BACKUP_DIR="$ROOT_DIR/backups/$BACKUP_TIMESTAMP"
if [[ -e "$BACKUP_DIR" ]]; then
  printf 'Backup destination already exists: %s\n' "$BACKUP_DIR" >&2
  exit 1
fi
COMPOSE=(docker compose --env-file .env -f docker/docker-compose.yml)
PASSPHRASE_FILE="$(mktemp)"

printf '%s' "$BACKUP_ENCRYPTION_PASSPHRASE" > "$PASSPHRASE_FILE"
chmod 600 "$PASSPHRASE_FILE"

APP_STOPPED=false
APP_WAS_RUNNING=false
BACKUP_DIR_CREATED=false
BACKUP_COMPLETE=false

cleanup() {
  rm -f "$PASSPHRASE_FILE"
  if [[ "$BACKUP_COMPLETE" != true && "$BACKUP_DIR_CREATED" == true ]]; then
    rm -rf "$BACKUP_DIR"
  fi
  if [[ "$APP_STOPPED" == true && "$APP_WAS_RUNNING" == true ]]; then
    "${COMPOSE[@]}" up -d app >/dev/null || true
  fi
}

trap cleanup EXIT

if "${COMPOSE[@]}" ps --status running --services | grep -qx "app"; then
  APP_WAS_RUNNING=true
fi

"${COMPOSE[@]}" stop app
APP_STOPPED=true

mkdir -p "$BACKUP_DIR/documents"
BACKUP_DIR_CREATED=true

"${COMPOSE[@]}" exec -T postgres sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc' > "$BACKUP_DIR/workpulse.dump"
aws s3 sync "s3://$S3_BUCKET" "$BACKUP_DIR/documents" --endpoint-url "$S3_ENDPOINT" --only-show-errors

if [[ ! -s "$BACKUP_DIR/workpulse.dump" ]]; then
  printf '%s\n' "Database backup is empty; backup is considered failed." >&2
  exit 1
fi

(
  cd "$BACKUP_DIR"
  find documents -type f -print0 | sort -z | xargs -0 -r sha256sum > documents.sha256
  sha256sum workpulse.dump > workpulse.dump.sha256
  tar -czf workpulse-backup.tar.gz workpulse.dump workpulse.dump.sha256 documents documents.sha256
)

gpg --batch --yes --pinentry-mode loopback --passphrase-file "$PASSPHRASE_FILE" \
  --symmetric --cipher-algo AES256 --s2k-digest-algo SHA512 --s2k-mode 3 --s2k-count 65011712 \
  --output "$BACKUP_DIR/workpulse-backup.tar.gz.gpg" "$BACKUP_DIR/workpulse-backup.tar.gz"

(
  cd "$BACKUP_DIR"
  sha256sum workpulse-backup.tar.gz.gpg > workpulse-backup.tar.gz.gpg.sha256
)

rm -f "$BACKUP_DIR/workpulse.dump" "$BACKUP_DIR/workpulse.dump.sha256" \
  "$BACKUP_DIR/documents.sha256" "$BACKUP_DIR/workpulse-backup.tar.gz"
rm -rf "$BACKUP_DIR/documents"
BACKUP_COMPLETE=true

printf 'Encrypted backup completed: %s\n' "$BACKUP_DIR/workpulse-backup.tar.gz.gpg"
