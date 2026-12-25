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
command -v aws >/dev/null 2>&1 || { printf '%s\n' "AWS CLI v2 is required on the host for object-store backups." >&2; exit 1; }

export AWS_ACCESS_KEY_ID="$S3_ACCESS_KEY_ID"
export AWS_SECRET_ACCESS_KEY="$S3_SECRET_ACCESS_KEY"
export AWS_DEFAULT_REGION="${S3_REGION:-auto}"
export AWS_EC2_METADATA_DISABLED=true
export AWS_REQUEST_CHECKSUM_CALCULATION=when_required
export AWS_RESPONSE_CHECKSUM_VALIDATION=when_required

umask 077
BACKUP_TIMESTAMP="$(date -u +%Y%m%dT%H%M%SZ)"
BACKUP_DIR="$ROOT_DIR/backups/$BACKUP_TIMESTAMP"
mkdir -p "$BACKUP_DIR/documents"

COMPOSE=(docker compose --env-file .env -f docker/docker-compose.yml)

"${COMPOSE[@]}" exec -T postgres sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc' > "$BACKUP_DIR/workpulse.dump"
aws s3 sync "s3://$S3_BUCKET" "$BACKUP_DIR/documents" --endpoint-url "$S3_ENDPOINT" --only-show-errors
(
  cd "$BACKUP_DIR"
  find documents -type f -print0 | sort -z | xargs -0 -r sha256sum > documents.sha256
)

if [[ ! -s "$BACKUP_DIR/workpulse.dump" ]]; then
  printf '%s\n' "Database backup is empty; backup is considered failed." >&2
  exit 1
fi

(cd "$BACKUP_DIR" && sha256sum workpulse.dump > workpulse.dump.sha256)

printf 'Backup completed: %s\n' "$BACKUP_DIR"
