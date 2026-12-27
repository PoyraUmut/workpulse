# WorkPulse Production Operations Runbook

**Status:** operational procedure prepared; production monitoring and alert delivery are not yet configured or verified.
**Scope:** controlled pilot and go-live operations only.

## 1. First deployment checklist

The production Compose stack contains PostgreSQL and the backend API only. The React/Vite frontend is deployed separately as static assets; it is not a Compose service. The Nginx example in `docker/nginx-workpulse.conf.example` is the API reverse proxy, not a complete frontend hosting configuration.

### Backend and database

1. Provision a supported Linux host with Docker Engine and the Compose plugin. Restrict inbound firewall/security-group access to SSH from trusted administration networks and public HTTPS (80/443 as required for certificate issuance). Do not publish PostgreSQL or backend port 8080 publicly.
2. Install the repository at `/opt/workpulse` and check out the exact release commit that passed CI. Do not deploy an unpinned moving branch during a release.
3. Copy root `.env.example` to `.env`; replace every placeholder. Use unique strong database/JWT/SMTP credentials, a Base64 32-byte MFA encryption key, a bucket-scoped R2 token, and a separate high-entropy backup passphrase. Restrict file permissions (for example, owner-only read/write). Never commit or paste secrets into tickets/chat.
4. Create the private R2 bucket and SMTP sender before startup. Configure the account-specific R2 endpoint, bucket, access key and secret. Set `APP_CORS_ALLOWED_ORIGINS` to the exact HTTPS frontend origin (scheme + host, no wildcard).
5. Configure DNS for the API hostname, install a valid TLS certificate, and adapt `docker/nginx-workpulse.conf.example` to that hostname and certificate paths. Enable the HTTP-to-HTTPS redirect. Keep the backend and PostgreSQL bound to loopback as in Compose.
6. From the repository root, start the stack:

```bash
docker compose --env-file .env -f docker/docker-compose.yml config
docker compose --env-file .env -f docker/docker-compose.yml up -d --build
docker compose --env-file .env -f docker/docker-compose.yml ps
curl --fail --silent --show-error http://127.0.0.1:8080/actuator/health
```

7. Validate the API externally over HTTPS, confirm database migrations completed, and inspect startup logs for failed migrations or provider configuration errors. Health alone does not prove R2 or SMTP works.

### Frontend static deployment

1. Build from the exact same release commit using the supported Node.js version and a clean dependency install.
2. Set `VITE_API_URL` at build time to the public API base URL (for example, `https://api.example.com`). This value is compiled into the static bundle; changing a server-side environment variable after the build does not change it.
3. Run `npm ci`, `npm run lint`, `npm test` and `npm run build` from `frontend/`. Publish the generated `frontend/dist/` directory to the chosen static hosting/CDN origin with HTTPS.
4. Configure SPA history fallback so unknown application routes serve `index.html`; serve hashed assets with long-lived immutable caching and `index.html` with revalidation/no-cache.
5. Set the backend `APP_CORS_ALLOWED_ORIGINS` to the exact frontend HTTPS origin, redeploy/restart the backend if changed, and verify browser login, refresh, navigation and API requests from the deployed origin.
6. Do not place secrets in `VITE_*` variables: frontend build variables are public to every browser user.

### Release evidence

Record the deployed backend commit, frontend commit/build identifier, API and frontend domains, TLS result, health result, browser smoke result, migration version, and operator/date. The actual host, DNS, TLS, static hosting, R2 and SMTP checks remain open until performed against the selected providers.

## 2. Real R2 and SMTP provider verification

Run these checks only after deployment, using a dedicated test organization, test employee and mailbox controlled by the operator. Never use a real employee's private mailbox or document. Keep credentials in the host's restricted `.env`; do not paste them into commands, chat or CI logs.

### Cloudflare R2

Load the deployment environment in a restricted shell and configure the AWS CLI for the R2-compatible endpoint:

```bash
set -a
. /opt/workpulse/.env
set +a
export AWS_ACCESS_KEY_ID="$S3_ACCESS_KEY_ID"
export AWS_SECRET_ACCESS_KEY="$S3_SECRET_ACCESS_KEY"
export AWS_DEFAULT_REGION="${S3_REGION:-auto}"
export AWS_EC2_METADATA_DISABLED=true
export AWS_REQUEST_CHECKSUM_CALCULATION=when_required
export AWS_RESPONSE_CHECKSUM_VALIDATION=when_required

aws s3api head-bucket --bucket "$S3_BUCKET" --endpoint-url "$S3_ENDPOINT"
TEST_FILE="$(mktemp)"
DOWNLOADED_FILE="$(mktemp)"
printf 'WorkPulse R2 verification %s\n' "$(date -u +%FT%TZ)" > "$TEST_FILE"
OBJECT_KEY="health-checks/workpulse-provider-check-$(date -u +%Y%m%dT%H%M%SZ).txt"
aws s3api put-object --bucket "$S3_BUCKET" --key "$OBJECT_KEY" --body "$TEST_FILE" --endpoint-url "$S3_ENDPOINT"
aws s3api head-object --bucket "$S3_BUCKET" --key "$OBJECT_KEY" --endpoint-url "$S3_ENDPOINT"
aws s3api get-object --bucket "$S3_BUCKET" --key "$OBJECT_KEY" "$DOWNLOADED_FILE" --endpoint-url "$S3_ENDPOINT"
cmp "$TEST_FILE" "$DOWNLOADED_FILE"
aws s3api delete-object --bucket "$S3_BUCKET" --key "$OBJECT_KEY" --endpoint-url "$S3_ENDPOINT"
if aws s3api head-object --bucket "$S3_BUCKET" --key "$OBJECT_KEY" --endpoint-url "$S3_ENDPOINT"; then
  echo "FAIL: object still exists after delete" >&2
  exit 1
fi
rm -f "$TEST_FILE" "$DOWNLOADED_FILE"
```

The final `head-object` is expected to fail after deletion. Record the bucket, test time, operator, successful upload/download/checksum/delete and provider request IDs where available. Also verify the token is scoped to the intended bucket and cannot list or access unrelated buckets using a separately authorized negative test; do not experiment with production credentials in an uncontrolled way. Confirm the application itself can upload and download a test employee document through its authorized UI/API path, because an AWS CLI check alone does not prove application configuration.

### SMTP

1. Use the configured production SMTP host/port with STARTTLS and the dedicated sender address. Confirm the provider accepts authenticated TLS; do not disable certificate verification.
2. From the deployed application, invite a test employee whose mailbox is controlled by the operator. Verify the invitation arrives, sender/from address is correct, links use the intended HTTPS frontend origin, and activation succeeds.
3. Trigger one supported notification in the test organization. Verify delivery in the recipient mailbox and provider delivery/event logs; inspect spam placement and SPF/DKIM/DMARC alignment for the sending domain.
4. In a controlled test, use a deliberately invalid recipient or provider-rejected address to observe retry/backoff and eventual failure handling. Confirm the failed message is visible to operators and an alert is delivered. Restore valid configuration after the test.
5. Record delivery timestamps, provider message IDs, retry/failure state and the operator. Redact mailbox addresses and message contents from shared evidence.

**Pass:** R2 upload, metadata read, download with byte-for-byte match, deletion and application-level document access all succeed; SMTP invitation and notification arrive through the real provider, and failure/retry handling is observable. Do not mark the 3% real-service item complete from LocalStack/Mailpit tests alone.

## 3. Service health

Run commands from the deployment root (/opt/workpulse in the example deployment):

\`\`\`bash
docker compose --env-file .env -f docker/docker-compose.yml ps
docker compose --env-file .env -f docker/docker-compose.yml logs --since=15m --tail=300 app
docker compose --env-file .env -f docker/docker-compose.yml logs --since=15m --tail=200 postgres
curl --fail --silent --show-error http://127.0.0.1:8080/actuator/health
\`\`\`

From an external network, verify the configured HTTPS API domain:

\`\`\`bash
curl --fail --silent --show-error https://api.<your-domain>/actuator/health
\`\`\`

Do not expose ports 8080 or 5432 publicly. The provided Compose file binds both to loopback; Nginx is the public TLS entry point. Confirm the actual firewall and cloud security-group rules independently.

A successful health response proves only that the application health endpoint responded. It does not prove email delivery, R2 access, database restore readiness or business workflow acceptance.

## 4. Backup schedule and freshness

The sample systemd timer runs daily around 02:30 with up to 15 minutes of randomized delay. Install it on the Linux host after the repository is deployed at `/opt/workpulse` and the root `.env` is configured:

```bash
sudo install -m 0644 /opt/workpulse/docker/workpulse-backup.service.example /etc/systemd/system/workpulse-backup.service
sudo install -m 0644 /opt/workpulse/docker/workpulse-backup.timer.example /etc/systemd/system/workpulse-backup.timer
sudo systemctl daemon-reload
sudo systemctl enable --now workpulse-backup.timer
sudo systemctl list-timers workpulse-backup.timer
```

The service runs as root with `WorkingDirectory=/opt/workpulse`; keep `.env` owner-readable only. The backup script deliberately stops the backend container while it captures PostgreSQL and the R2 document bucket so the two data sets are consistent, then restarts the backend if it was running. **This causes a short service interruption during every backup.** Schedule the timer during the quietest agreed window and measure the actual interruption during the pilot. Do not claim zero-downtime backups.

The script writes an encrypted archive under `/opt/workpulse/backups/<UTC timestamp>/`. It does not upload that encrypted archive to a second off-site destination: the S3/R2 sync is from the document bucket to the host as part of building the archive. Configure a separate restricted off-site backup copy/replication policy and verify it independently before pilot.

After installing and enabling it, verify:

\`\`\`bash
systemctl status workpulse-backup.timer
systemctl list-timers workpulse-backup.timer
systemctl status workpulse-backup.service
journalctl -u workpulse-backup.service --since=24h --no-pager
find backups -maxdepth 2 -type f -name 'workpulse-backup.tar.gz.gpg' -printf '%TY-%Tm-%Td %TH:%TM %p\\n' | sort
\`\`\`

Alert if the most recent successful encrypted backup is older than 24 hours, the timer is inactive, the service exits unsuccessfully, or the backup destination is nearing its storage limit. A file's existence alone is not proof that it can be restored; maintain periodic isolated restore drills.

Keep the backup encryption passphrase outside the server and outside the backup destination. Restrict access to the deployment .env and backup directory.

## 5. Host and container checks

At least daily during the pilot, inspect:

\`\`\`bash
df -h
free -h
docker system df
docker compose --env-file .env -f docker/docker-compose.yml ps
\`\`\`

Review application and database logs for repeated restarts, database connection failures, migration failures, storage errors, SMTP failures and unexpected authorization errors. Do not copy raw logs into public tickets; redact email addresses, tokens, identifiers and personal data first.

The Compose configuration applies bounded JSON log rotation. Host-level disk, CPU, memory and container restart alerts still need to be configured with the selected hosting/monitoring provider.

## 6. Incident response

1. Record the incident start time, affected tenant(s), user-visible symptom and the first observed error. Avoid collecting unnecessary employee data.
2. Check container state, /actuator/health, recent application/database logs, host disk space and provider status.
3. If the issue is limited to email or object storage, preserve evidence and avoid destructive retries. Check provider credentials, endpoint/bucket configuration, quota and provider-side errors.
4. If data integrity is uncertain, stop writes through the application and preserve the current database and object-store state before attempting repair.
5. Restore only from a verified backup into an isolated environment first. Validate database records and document objects before planning any production recovery. Never test a restore against the only production copy.
6. Record actions, timestamps, recovery point and recovery duration. Notify affected organization owners through the approved incident channel.
7. After recovery, rotate any credential suspected of exposure and document the root cause and corrective action.

## 7. Credential rotation

Rotate database, SMTP, R2, JWT/MFA and backup-encryption credentials independently. Use the hosting secret store or restricted local .env; never commit secrets or place them in CI logs. Plan rotation so application and provider values are updated together, restart only the affected service, then verify health and the relevant real integration. Keep the backup passphrase recovery copy offline and separately controlled.

## 8. Alerts required before pilot

Configure and test alert delivery to a named operator for:
- API health endpoint unavailable or repeated backend restarts.
- PostgreSQL unavailable, storage nearing capacity or database connection exhaustion.
- No successful encrypted backup within 24 hours, failed backup timer/service, or insufficient backup storage.
- SMTP permanent delivery failures or sustained retry backlog.
- R2 authorization failures, object upload/download failures or bucket quota issues.
- Host disk, memory or CPU saturation.

The alert destination, escalation owner and acknowledgement expectations are deployment-specific and must be filled in before pilot. No monitoring provider or alert destination is assumed by this document.

## 9. Pilot operator record

Before accepting pilot traffic, record:
- Production API and frontend domains:
- Hosting provider / region:
- Primary operator and backup contact:
- Monitoring provider and alert destination:
- Backup destination and retention:
- Last successful backup timestamp:
- Last isolated restore drill and measured RPO/RTO:
- Last SMTP delivery test:
- Last R2 access test:
- Incident communication channel:

Do not mark production operations as complete until alerts have been triggered and received in a controlled test, and an operator has demonstrated the incident and restore procedures.
