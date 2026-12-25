# Testing Strategy and Acceptance Criteria

## Current baseline
Backend contains JUnit 5/Mockito service unit tests across multiple modules. Frontend package currently has no dedicated Vitest/RTL/Playwright setup. This is target strategy, not current coverage.

## Test layers
- Backend unit: JUnit 5 + Mockito.
- Backend integration: Spring Boot Test + Testcontainers PostgreSQL.
- API/security: MockMvc + Spring Security Test.
- Frontend component: Vitest + React Testing Library.
- End-to-end: Playwright.
- Static/build: Maven, npm lint/build.
Use PostgreSQL for DB-specific integration behavior; H2 is not an equivalent substitute.

## P0 security
- Cross-tenant read/update/delete denied, including reports, pagination and exports.
- JWT userId/orgId/role mismatch rejected; disabled user and role change invalidate stale authority.
- Employee can access only own data.
- Manager restricted to assigned branch/department; salary denied absent explicit permission.
- Audit endpoints require audit permission.
- Document download rechecks current authorization.
- Super Admin has no implicit tenant data access.
- Invitation token is hashed, single-use, expiring and revocable.
- Refresh rotation invalidates prior token when implemented.

## Domain matrix
**People:** employee without login; owner without employee; optional contact email; invite expiry/resend/revoke; archive/rehire history; non-overlapping assignments and same-tenant relations.

**Leave:** pending/rejected no deduction; approval posts exactly one ledger transaction; cancellation reversal; concurrent approval; policy snapshot; overlap/weekend/holiday/hourly/shift/overnight; approver scope.

**Scheduling:** overlap/double booking; overnight and recurring shifts; leave conflict; bulk assignment errors; planned-time snapshot; Manager scope; standard-hours org without shift assignments.

**Attendance:** principal-derived employee identity; one open session; valid break sequence; multiple breaks/overnight; missing checkout incomplete; correction preserves events; schedule-based approved overtime; UTC/timezone.

**Compensation/period close:** effective salary history; base + approved additions - approved deductions; no unapproved overtime; Manager salary denied; employee own published summary; closed period immutable; approved correction; branch and Owner views consistent.

**Documents/notifications:** size/type validation; private storage; out-of-scope download denied; access log; own-notification scope; outbox idempotency; email failure doesn't roll back; retries observable.

**SaaS:** one 30-day trial; expiry restriction with data preserved; period-start active employee billing; receipt not approval; seven-day grace; cancellation at paid-period end; no auto-delete.

## Critical E2E journeys
1. Onboarding -> setup -> branch/department -> employee -> invite/activate.
2. Employee leave request -> Manager approval -> balance/calendar -> notification.
3. Publish shift -> employee views -> clock in/out -> correction review.
4. Monthly attendance -> overtime approval -> compensation -> branch close -> Owner overview.
5. Trial -> payment request -> Super Admin approval -> subscription active.
6. Document upload -> HR review -> unauthorized download denied.
7. Termination -> account disabled -> future shifts reviewed -> history retained.

## Manual verification — MinIO application credentials

CI now starts a real MinIO container, applies the same initialization script used by Compose, and checks application-credential upload/download/delete plus denial of bucket-wide listing and administrative API access. This does not yet exercise the Spring Boot S3 client or the complete Compose startup path. Complete these additional steps on a developer machine before deployment:

1. Update the root local `.env` (never commit it) with `MINIO_APP_USER` and `MINIO_APP_PASSWORD`, using unique strong credentials separate from `MINIO_ROOT_USER` / `MINIO_ROOT_PASSWORD`.
2. Pull the latest branch and review the Compose diff and environment variable names.
3. Start the full stack and confirm the MinIO initialization container exits successfully before the backend starts.
4. Verify the dedicated application user exists and has the `workpulse-documents` policy attached. Confirm the bucket remains private.
5. Exercise document upload/download/delete through the WorkPulse application, thereby testing the Spring Boot AWS SDK configuration rather than only the MinIO CLI. Inspect backend logs for authorization or signature errors.
6. Restart the stack and repeat the checks to verify Compose initialization is repeatable. Do not rotate an existing application user's password by editing `.env` alone; verify/update the MinIO user credentials in the server first.
7. Record the tested Compose/MinIO versions and outcome here or in the release checklist. Do not mark the full integration gate complete based on CI's MinIO CLI policy test alone.

For an existing deployment, take a backup before changing storage credentials. Keep root credentials for administrative backup/restore scripts; the backend must use only the dedicated application credentials. Never paste real secrets into issues, commits or chat logs.

## Release gate
No P0 defects; all P1 journeys pass; backend unit/integration and frontend lint/build/component/E2E pass; tenant/branch/sensitive-data authorization tests pass; migrations work on clean/upgraded PostgreSQL; backup restore meets RPO 24h/RTO 8h; no committed secrets; production CORS/auth/storage verified; no core placeholder routes; OpenAPI current; KVKK/leave/overtime/retention legally reviewed.
