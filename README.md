# WorkPulse

**Workforce Management & HR SaaS for small and medium-sized businesses**

WorkPulse is a multi-tenant workforce and HR management platform for organizations with approximately 10–100 employees. The product is intended to support both standard-hours office teams and shift-based operations through one responsive web application.

> **Project status:** Core MVP implementation is substantially complete; controlled pilot and production go-live are not yet verified. The remaining work is frozen to the eight weighted go-live items in [Go-Live Remaining 25%](docs/ai/GO_LIVE_REMAINING_25.md). No unrelated feature development or broad security expansion is in scope. Core HR workflows have PostgreSQL-backed HTTP integration coverage for workspace onboarding through employee activation, leave approval, shift/attendance, payroll creation/approval/payment/period close, document access, subscription activation/cancellation/expiry and employee offboarding/rehire. The monthly workforce-planning implementation and its CI coverage are complete; office/shift pilot acceptance remains open. Remaining release gates are the isolated real-database migration rehearsal, real production deployment and R2/SMTP checks, production backup/restore and monitoring, pilot acceptance, and expert legal/payroll review. The bounded MVP tenant-isolation baseline is closed; this does not replace ongoing defect-specific security testing. Start AI-assisted closeout with [Codex Handoff](docs/ai/CODEX_HANDOFF.md) and [Current State](docs/ai/CURRENT_STATE.md).

## Product scope

The intended MVP brings together:

- Organization, branch, department, employee, and employment history
- Employee self-service, invitations, and role/scope-based access
- Leave types, policies, requests, approvals, and balances
- Standard work schedules, shift templates, shift assignments, and calendars
- Attendance sessions, breaks, corrections, and overtime approval
- Compensation history, monthly payroll, and internal Turkish statutory payroll calculations for supported legal profiles
- Documents with permission-based visibility
- In-app and email notifications
- Dashboards, operational reports, exports, and monthly period close
- SaaS trial, subscription, manual payment review, and support tickets

The MVP is deliberately a **modular monolith** backed by PostgreSQL. It is not intended to introduce microservices, a native mobile app, electronic statutory declaration filing, accounting integrations, or advanced workforce optimization. Statutory payroll remains limited to supported profiles and validated legal periods; see [Product Requirements](docs/ai/PRODUCT.md) and [Current State](docs/ai/CURRENT_STATE.md).

## Technology

| Area | Current repository |
|---|---|
| Backend | Java 21, Spring Boot 3.5.16, Maven |
| Persistence | PostgreSQL 17, Spring Data JPA, Flyway |
| Security | Spring Security, JWT, BCrypt |
| API | REST, springdoc-openapi / Swagger |
| Frontend | React 19, Vite 8, React Router 7 |
| Client state/data | Redux Toolkit, TanStack Query, Axios |
| UI | Tailwind CSS, Lucide React, Recharts, Sonner |
| Tests | JUnit 5, Mockito, Node.js test runner, production-preview smoke checks |
| Local infrastructure | Docker Compose for PostgreSQL and backend |

The frontend is deployed separately and is not currently included as a Docker Compose service. The repository's exact current implementation is documented in [Current State](docs/ai/CURRENT_STATE.md).

## Repository layout

```text
workpulse/
├── backend/                 # Spring Boot API, migrations, and tests
├── frontend/                # React application
├── docker/                  # Local PostgreSQL/backend Compose setup
├── docs/
│   ├── ai/                  # Canonical product and engineering documentation
│   └── features/            # Historical implementation changelog
├── .github/workflows/       # GitHub Actions
└── README.md
```

## Getting started

### Prerequisites

- JDK 21
- Docker Desktop with Docker Compose, or a local PostgreSQL 17 instance
- Node.js compatible with the Vite version in `frontend/package.json`

### Backend

From the repository root:

```powershell
cd docker
docker compose up -d postgres
cd ../backend
.\mvnw.cmd spring-boot:run
```

For the local development database only:

```powershell
docker compose -f docker/docker-compose.yml up -d postgres
```

The production Compose stack now uses Cloudflare R2 through the existing S3-compatible adapter; no MinIO container is required. Before startup, provision a private R2 bucket and a bucket-scoped Object Read & Write API token, then copy `.env.example` to `.env` and replace every placeholder with real secrets, the account-specific R2 endpoint, bucket and SMTP/CORS settings. See [Testing & Acceptance](docs/ai/TESTING.md) for provider setup and live verification:

```powershell
docker compose --env-file .env -f docker/docker-compose.yml up -d --build
```

The full-stack setup requires explicit database, SMTP, JWT, MFA-encryption, R2 bucket-scoped credentials, and frontend-origin configuration. Do not use example values in a deployed environment. Generate `MFA_ENCRYPTION_KEY` as Base64 encoding of exactly 32 random bytes (for example, `openssl rand -base64 32`) and use a separate strong random JWT secret (for example, `openssl rand -base64 48`). The frontend is still deployed separately; set `APP_CORS_ALLOWED_ORIGINS` to its exact HTTPS origin. Configure DNS/TLS and a reverse proxy before exposing the backend publicly. Install AWS CLI v2 on the host for backup/restore. CI validates configuration and shell syntax only; it does not prove live R2 access or bucket-scoped permissions. Complete the live storage and recovery checklist in [Testing & Acceptance](docs/ai/TESTING.md).

### Backups

After the stack is running, create a database and private R2 document-store backup:

```bash
bash docker/backup.sh
```

The script requires AWS CLI v2, GnuPG, the S3 settings and a high-entropy `BACKUP_ENCRYPTION_PASSPHRASE` in the ignored root `.env`. It temporarily stops the backend so the PostgreSQL dump and document-object snapshot are taken without concurrent application writes, then restarts it. The timestamped backup under the ignored root `backups/` directory contains an AES-256 encrypted archive and a SHA-256 checksum for that encrypted archive. Plaintext dump/object files are removed after encryption. Store the passphrase separately and offline; without it the archive cannot be restored. The restore script verifies the encrypted archive checksum, decrypts into a temporary directory, verifies database/document manifests, and only then asks for destructive restore confirmation. It also retains compatibility with older unencrypted backup folders.

Example systemd service/timer files are provided in `docker/workpulse-backup.service.example` and `docker/workpulse-backup.timer.example`. They assume the repository is installed at `/opt/workpulse`; adjust that path before installing:

```bash
sudo cp docker/workpulse-backup.service.example /etc/systemd/system/workpulse-backup.service
sudo cp docker/workpulse-backup.timer.example /etc/systemd/system/workpulse-backup.timer
sudo systemctl daemon-reload
sudo systemctl enable --now workpulse-backup.timer
systemctl list-timers workpulse-backup.timer
journalctl -u workpulse-backup.service
```

The service runs as root because it controls Docker and reads the root-owned deployment environment file. The backup/restore scripts use a shared lock to prevent concurrent operations. Replicate completed encrypted archives to a separate off-site destination and define a retention policy. Off-site replication, retention cleanup and a successful isolated restore drill are still operational tasks; a backup is not considered production-ready until restoration has been rehearsed on an isolated environment.

To restore a selected backup, stop writes to the system and run:

```bash
bash docker/restore.sh YYYYMMDDTHHMMSSZ
```

The restore script requires typing `RESTORE`, stops the backend, restores the PostgreSQL dump and synchronizes document objects from the selected backup (deleting objects not present in that backup), then starts the backend. It is destructive to the current database and object bucket. Rehearse it against an isolated environment first; no successful restore drill has yet been recorded.

### Frontend

```powershell
cd frontend
npm install
npm run dev
```

Set `VITE_API_URL` to the backend base URL expected by `frontend/src/lib/axios.js`. The current local CORS configuration allows `http://localhost:5173`.

### Tests and checks

```powershell
cd backend
.\mvnw.cmd test

cd ../frontend
npm run lint
npm run build
```

The frontend CI runs Node-based regression tests for navigation, authentication-session storage and API error handling, a production build, preview-route smoke checks, Playwright Chromium browser checks and lint. Current Playwright scenarios include login validation, protected-route redirection, mocked login/dashboard navigation, employee leave submission and manager leave approval. The API is mocked in these browser scenarios; they do not replace backend-connected E2E tests or prove persisted business workflows.

## API documentation

When the backend is running, inspect the live OpenAPI/Swagger configuration rather than treating a manually maintained endpoint list as authoritative. The current configured paths are `/swagger-ui` and `/api-docs`.

## Documentation map

The canonical documentation for AI coding agents and contributors lives in [docs/ai/README.md](docs/ai/README.md).

| Document | Purpose |
|---|---|
| [Product](docs/ai/PRODUCT.md) | Product vision, MVP scope, confirmed decisions, and business rules |
| [Current State](docs/ai/CURRENT_STATE.md) | What the repository actually implements today |
| [Architecture](docs/ai/ARCHITECTURE.md) | System boundaries and technical architecture |
| [Domain](docs/ai/DOMAIN.md) | Domain concepts and target business workflows |
| [Database](docs/ai/DATABASE.md) | Current migrations, data model constraints, and target evolution |
| [Auth & Security](docs/ai/AUTH.md) | Authentication, authorization, tenancy, and security requirements |
| [API](docs/ai/API.md) | Existing API surface versus proposed target API |
| [Frontend](docs/ai/FRONTEND.md) | Frontend architecture, routes, UX rules, and missing screens |
| [Roadmap](docs/ai/ROADMAP.md) | Sequenced delivery plan and release gates |
| [Go-Live Remaining 25%](docs/ai/GO_LIVE_REMAINING_25.md) | Binding, scope-frozen list of all remaining work and acceptance criteria |\n| [MVP Finalization](docs/ai/FINALIZATION.md) | Supporting implementation checklist and deferred local tasks |
| [Development Guide](docs/ai/DEVELOPMENT.md) | Rules for contributors and AI coding agents |
| [Testing & Acceptance](docs/ai/TESTING.md) | Test strategy, acceptance criteria, and release checklist |

## Product principles

1. Keep daily HR operations understandable for non-technical managers.
2. Support office and shift-based businesses without forcing every customer into shift planning.
3. Preserve employee and operational history; do not erase historical records to simplify current state.
4. Enforce organization, branch, department, role, and sensitive-data permissions on the server.
5. Make policy-dependent calculations configurable and effective-dated.
6. Build backend and frontend workflows together; a backend endpoint alone is not a completed product feature.
7. Clearly distinguish implemented behavior from planned behavior.

## License

See [LICENSE](LICENSE).
