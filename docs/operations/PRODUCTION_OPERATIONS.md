# WorkPulse Production Operations Runbook

**Status:** operational procedure prepared; production monitoring and alert delivery are not yet configured or verified.
**Scope:** controlled pilot and go-live operations only.

## 1. Service health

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

## 2. Backup schedule and freshness

The sample systemd timer runs daily around 02:30 with up to 15 minutes of randomized delay. After installing and enabling it, verify:

\`\`\`bash
systemctl status workpulse-backup.timer
systemctl list-timers workpulse-backup.timer
systemctl status workpulse-backup.service
journalctl -u workpulse-backup.service --since=24h --no-pager
find backups -maxdepth 2 -type f -name 'workpulse-backup.tar.gz.gpg' -printf '%TY-%Tm-%Td %TH:%TM %p\\n' | sort
\`\`\`

Alert if the most recent successful encrypted backup is older than 24 hours, the timer is inactive, the service exits unsuccessfully, or the backup destination is nearing its storage limit. A file's existence alone is not proof that it can be restored; maintain periodic isolated restore drills.

Keep the backup encryption passphrase outside the server and outside the backup destination. Restrict access to the deployment .env and backup directory.

## 3. Host and container checks

At least daily during the pilot, inspect:

\`\`\`bash
df -h
free -h
docker system df
docker compose --env-file .env -f docker/docker-compose.yml ps
\`\`\`

Review application and database logs for repeated restarts, database connection failures, migration failures, storage errors, SMTP failures and unexpected authorization errors. Do not copy raw logs into public tickets; redact email addresses, tokens, identifiers and personal data first.

The Compose configuration applies bounded JSON log rotation. Host-level disk, CPU, memory and container restart alerts still need to be configured with the selected hosting/monitoring provider.

## 4. Incident response

1. Record the incident start time, affected tenant(s), user-visible symptom and the first observed error. Avoid collecting unnecessary employee data.
2. Check container state, /actuator/health, recent application/database logs, host disk space and provider status.
3. If the issue is limited to email or object storage, preserve evidence and avoid destructive retries. Check provider credentials, endpoint/bucket configuration, quota and provider-side errors.
4. If data integrity is uncertain, stop writes through the application and preserve the current database and object-store state before attempting repair.
5. Restore only from a verified backup into an isolated environment first. Validate database records and document objects before planning any production recovery. Never test a restore against the only production copy.
6. Record actions, timestamps, recovery point and recovery duration. Notify affected organization owners through the approved incident channel.
7. After recovery, rotate any credential suspected of exposure and document the root cause and corrective action.

## 5. Credential rotation

Rotate database, SMTP, R2, JWT/MFA and backup-encryption credentials independently. Use the hosting secret store or restricted local .env; never commit secrets or place them in CI logs. Plan rotation so application and provider values are updated together, restart only the affected service, then verify health and the relevant real integration. Keep the backup passphrase recovery copy offline and separately controlled.

## 6. Alerts required before pilot

Configure and test alert delivery to a named operator for:
- API health endpoint unavailable or repeated backend restarts.
- PostgreSQL unavailable, storage nearing capacity or database connection exhaustion.
- No successful encrypted backup within 24 hours, failed backup timer/service, or insufficient backup storage.
- SMTP permanent delivery failures or sustained retry backlog.
- R2 authorization failures, object upload/download failures or bucket quota issues.
- Host disk, memory or CPU saturation.

The alert destination, escalation owner and acknowledgement expectations are deployment-specific and must be filled in before pilot. No monitoring provider or alert destination is assumed by this document.

## 7. Pilot operator record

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
