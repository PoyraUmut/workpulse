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
if [[ ! -d "$BACKUP_DIR" ]]; then
  printf 'Backup directory is missing: %s\n' "$BACKUP_DIR" >&2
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

RESTORE_TMP_DIR=""
PASSPHRASE_FILE=""
RESTORE_DIR="$BACKUP_DIR"

cleanup() {
  if [[ -n "$RESTORE_TMP_DIR" ]]; then
    rm -rf "$RESTORE_TMP_DIR"
  fi
  if [[ -n "$PASSPHRASE_FILE" ]]; then
    rm -f "$PASSPHRASE_FILE"
  fi
}

trap cleanup EXIT

ENCRYPTED_ARCHIVE="$BACKUP_DIR/workpulse-backup.tar.gz.gpg"
if [[ -s "$ENCRYPTED_ARCHIVE" ]]; then
  : "${BACKUP_ENCRYPTION_PASSPHRASE:?BACKUP_ENCRYPTION_PASSPHRASE is required in .env}"
  command -v gpg >/dev/null 2>&1 || { printf '%s\n' "GnuPG is required on the host for encrypted restore." >&2; exit 1; }

  if [[ ! -s "$BACKUP_DIR/workpulse-backup.tar.gz.gpg.sha256" ]]; then
    printf '%s\n' "Encrypted backup checksum is missing; restore aborted." >&2
    exit 1
  fi

  if ! (cd "$BACKUP_DIR" && sha256sum --check --status workpulse-backup.tar.gz.gpg.sha256); then
    printf '%s\n' "Encrypted backup checksum verification failed; restore aborted." >&2
    exit 1
  fi

  RESTORE_TMP_DIR="$(mktemp -d)"
  PASSPHRASE_FILE="$(mktemp)"
  chmod 700 "$RESTORE_TMP_DIR"
  chmod 600 "$PASSPHRASE_FILE"
  printf '%s' "$BACKUP_ENCRYPTION_PASSPHRASE" > "$PASSPHRASE_FILE"

  gpg --batch --yes --pinentry-mode loopback --passphrase-file "$PASSPHRASE_FILE" \
    --output "$RESTORE_TMP_DIR/workpulse-backup.tar.gz" --decrypt "$ENCRYPTED_ARCHIVE"

  if tar -tzf "$RESTORE_TMP_DIR/workpulse-backup.tar.gz" | grep -Eq '(^/|(^|/)\.\.(/|$))'; then
    printf '%s\n' "Backup archive contains an unsafe path; restore aborted." >&2
    exit 1
  fi

  mkdir -p "$RESTORE_TMP_DIR/extracted"
  tar -xzf "$RESTORE_TMP_DIR/workpulse-backup.tar.gz" -C "$RESTORE_TMP_DIR/extracted"
  RESTORE_DIR="$RESTORE_TMP_DIR/extracted"
else
  printf '%s\n' "Using legacy unencrypted backup format. Create a new encrypted backup after restoring." >&2
fi

if [[ ! -s "$RESTORE_DIR/workpulse.dump" || ! -s "$RESTORE_DIR/workpulse.dump.sha256" || ! -f "$RESTORE_DIR/documents.sha256" || ! -d "$RESTORE_DIR/documents" ]]; then
  printf 'Backup contents are incomplete or missing: %s\n' "$RESTORE_DIR" >&2
  exit 1
fi

if ! (cd "$RESTORE_DIR" && sha256sum --check --status workpulse.dump.sha256); then
  printf '%s\n' "Database backup checksum verification failed; restore aborted." >&2
  exit 1
fi

if ! (
  cd "$RESTORE_DIR"
  cmp -s documents.sha256 <(find documents -type f -print0 | sort -z | xargs -0 -r sha256sum)
); then
  printf '%s\n' "Document backup file set does not match its checksum manifest; restore aborted." >&2
  exit 1
fi

if [[ -s "$RESTORE_DIR/documents.sha256" ]] && ! (cd "$RESTORE_DIR" && sha256sum --check --status documents.sha256); then
  printf '%s\n' "Document backup checksum verification failed; restore aborted." >&2
  exit 1
fi

printf 'WARNING: this replaces the current WorkPulse database and document objects with backup %s.\n' "$BACKUP_TIMESTAMP"
read -r -p 'Type RESTORE to continue: ' CONFIRMATION
if [[ "$CONFIRMATION" != "RESTORE" ]]; then
  printf '%s\n' "Restore cancelled."
  exit 1
fi

COMPOSE=(docker compose --env-file .env -f docker/docker-compose.yml)
APP_WAS_RUNNING=false
if "${COMPOSE[@]}" ps --status running --services | grep -qx "app"; then
  APP_WAS_RUNNING=true
fi
"${COMPOSE[@]}" stop app
"${COMPOSE[@]}" exec -T postgres sh -c 'pg_restore -U "$POSTGRES_USER" -d "$POSTGRES_DB" --clean --if-exists --no-owner' < "$RESTORE_DIR/workpulse.dump"
aws s3 sync "$RESTORE_DIR/documents" "s3://$S3_BUCKET" --endpoint-url "$S3_ENDPOINT" --delete --only-show-errors
if [[ "$APP_WAS_RUNNING" == true ]]; then
  "${COMPOSE[@]}" up -d app
else
  printf '%s\n' "Restore completed; backend remains stopped because it was stopped before restore."
fi

printf 'Restore completed from: %s\n' "$BACKUP_TIMESTAMP"
