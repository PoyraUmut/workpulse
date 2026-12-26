# Architecture

## System shape
WorkPulse target is a **modular monolith**: responsive React web client, Spring Boot REST API and one PostgreSQL database with shared tenant-owned tables. Do not introduce microservices, Redis, RabbitMQ or another database for MVP without a documented requirement.

```text
React web client
  ├─ Router / role-aware layouts
  ├─ Feature modules / API clients
  └─ Session and query state
       │ HTTPS + Bearer access token
       ▼
Spring Boot API (modular monolith)
  ├─ Authentication / authorization / tenant context
  ├─ Organization and people
  ├─ Leave / scheduling / attendance
  ├─ Compensation / period close
  ├─ Documents / notifications
  ├─ Reports / subscription / support
  └─ Shared validation, audit, errors
       ├─ PostgreSQL
       ├─ Private S3-compatible object storage (AWS SDK v2 adapter; Cloudflare R2 deployment target)
       └─ Email provider (outbox-driven target)
```

## Backend layering
Current backend is package-by-feature under `backend/src/main/java/com/workpulse`. Preserve `Controller -> Service -> Repository -> Entity`. DTOs and mappers belong to their domain. Controllers handle transport/validation/status; services own business rules, tenant/scope checks, transactions and audit; repositories constrain tenant data.

## Domain boundaries
Target modules: Platform (plans/subscriptions/payments/support); Organization (organization/branch/department/settings/holidays); People (user/employee/employment/assignment/invitation); Leave; Scheduling; Attendance; Compensation; Documents; Notifications; Reporting; Audit. Avoid circular dependencies and uncontrolled cross-module repository access.

## Multi-tenancy
MVP uses one PostgreSQL DB and shared tables with `organization_id`; RLS is not planned.
- Never trust client organizationId.
- Resolve identity/organization from current server-side user.
- Every find-by-id constrains entity ID and organization ID.
- Validate same-tenant ownership of linked entities.
- Add negative cross-tenant tests for reads, writes, exports, downloads and reports.
- In the MVP, Manager access is direct-report-only; branch/department membership is an employee attribute/filter and does not independently grant authorization. Any branch/department-scoped manager model is a future scope change.
- Platform operations are separate from tenant operations.

## Persistence and transactions
PostgreSQL is source of truth; Flyway owns schema changes. Use transactions for multi-record workflows, immutable event/ledger/history for traceable corrections, effective dates and snapshots for policy/schedule changes, BigDecimal for money, UTC persisted instants and organization timezone for display. Index based on tenant-first query patterns.

## External services and async work
MVP target uses private object storage and transactional email. PostgreSQL outbox/job processing is sufficient initially; Redis/RabbitMQ not required. Write outbox event in business transaction; deliver asynchronously with idempotency, bounded retries and observable failure state. Email failure must not roll back business actions. Never log secrets or document contents.

## Frontend
React feature-first. Shared app shell/router/API/session/query/UI primitives outside features. Feature owns API functions/hooks/pages/components. TanStack Query for server state; Redux for cross-feature client state. Build frontend alongside backend; placeholder is not completion.

## Deployment target
Managed app and PostgreSQL preferred. Private storage, TLS, external secrets, backups and health monitoring required before production. Daily encrypted DB/file backups stored separately; target RPO 24h/RTO 8h with restore drills. Separate dev/staging/prod config; never commit credentials.


## Document storage
The document domain depends on the `FileStorageService` abstraction. `STORAGE_PROVIDER=local` selects the path-hardened local filesystem provider; `STORAGE_PROVIDER=s3` selects the AWS SDK v2 S3 provider. The production Docker Compose stack selects S3 storage and targets Cloudflare R2. S3-compatible endpoint, region and bucket are configured with `S3_ENDPOINT`, `S3_REGION` and `S3_BUCKET`; credentials use the standard AWS SDK provider chain through bucket-scoped `AWS_ACCESS_KEY_ID` and `AWS_SECRET_ACCESS_KEY` values. For R2, use the account-specific endpoint and `auto` region. The adapter enables path-style addressing and limits automatic request checksums to required cases for provider compatibility. Compose does not provision MinIO or create a bucket; the private R2 bucket and scoped Object Read & Write token must be provisioned separately. Do not expose the bucket publicly or return object URLs directly; downloads must continue through the authenticated API. Moving existing local files to object storage requires an explicit migration/backfill and verification process.
