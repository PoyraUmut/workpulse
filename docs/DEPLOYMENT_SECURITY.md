# Deployment and Security Notes

## Docker Compose

The Compose stack reads the project-root `.env` file, matching the repository's existing setup instructions. Create it by copying the committed template:

```bash
cp .env.example .env
```

Replace every placeholder with real values before starting the stack. The Compose configuration overrides `DB_URL` to use the internal PostgreSQL service hostname. The production profile reads database credentials from `DB_USERNAME` / `DB_PASSWORD`, falling back to `POSTGRES_USER` / `POSTGRES_PASSWORD` for the Compose stack.

Use a unique, randomly generated database password and a JWT signing secret of at least 32 bytes. Configure SMTP credentials from the mail provider. Do not commit `.env`.

Start the stack from the repository root:

```bash
docker compose --env-file .env -f docker/docker-compose.yml up --build -d
```

The backend waits for the PostgreSQL health check before starting. PostgreSQL data is stored in the named `postgres_data` volume.

For local development without the full stack, the `dev` profile uses local PostgreSQL defaults. Mail settings can be supplied through `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, and `MAIL_PASSWORD`. The fallback mail host is localhost and does not represent a production SMTP service.

## Container runtime controls

The backend image runs as the unprivileged `workpulse` user (UID/GID 10001), not root. Its Docker health check calls `/actuator/health`; the production profile exposes health/info and enables liveness/readiness probes. Application logs go to standard output so the container runtime can collect them; do not depend on a writable in-container log file.

The Compose backend service uses a read-only root filesystem, a bounded temporary filesystem at `/tmp` for multipart/JVM temporary files, drops Linux capabilities, enables `no-new-privileges`, and bounds JSON-file logs to five 10 MB files. Both services use restart policies and graceful stop windows. The backend and PostgreSQL host ports bind to loopback only; they are not directly exposed to the public internet.

For a single-host deployment, place a maintained TLS reverse proxy on the host and proxy HTTPS traffic to `127.0.0.1:8080`. A starter Nginx server block is provided in `docker/nginx-workpulse.conf.example`; replace the example API hostname, provision certificates, install the file in the host's Nginx sites configuration, and validate it with `nginx -t` before reload. The production Spring profile honors forwarded HTTPS headers; the backend port must remain loopback-only so clients cannot bypass the trusted proxy. Restrict the PostgreSQL port to local administration only. The React frontend remains a separate deployment; set its production API base URL to the public HTTPS backend origin and set `APP_CORS_ALLOWED_ORIGINS` to the exact frontend origin.

After startup, verify the backend container reports `healthy` and that the health endpoint returns HTTP 200:

```bash
docker compose --env-file .env -f docker/docker-compose.yml ps
curl --fail --silent --show-error http://127.0.0.1:8080/actuator/health
```

A healthy container only proves that the process and configured health contributors respond. It does not prove public TLS, browser CORS, R2 bucket policy, SMTP delivery, backup scheduling or successful restore.

## Credential exposure response

Credentials were previously present in tracked development configuration. Removing a credential from the latest file does not remove it from Git history or invalidate it.

Before any public or production deployment:

1. Rotate the SMTP credentials in the mail provider.
2. Replace any database password that was ever used outside an isolated local environment.
3. Generate a new JWT signing secret and update every running backend instance together.
4. Review GitHub Actions logs, deployment logs, and provider access logs for unexpected use.
5. Store production secrets in the deployment platform's secret manager, not in Git.

History rewriting is not a substitute for credential rotation. If repository history must be purged, coordinate a repository-wide history rewrite and require every clone/fork to resynchronize. Do not force-push as part of routine deployment configuration fixes.

## Verification still required

GitHub Actions validates the backend build/tests and frontend lint/build. A successful CI run does not prove a live deployment is healthy. Before release, run the Docker Compose stack with real environment values and verify database migrations, backend health, SMTP delivery, and the frontend-to-backend integration.