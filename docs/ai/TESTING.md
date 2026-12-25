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

**Documents/notifications:** size/type validation; private storage; out-of-scope download denied; access log; own-notification scope; outbox idempotency including concurrent duplicate enqueue; email failure doesn't roll back; retry/backoff and stale-claim recovery observable.

Email delivery is intentionally at-least-once, not exactly-once: if the SMTP provider accepts a message and the process crashes before the outbox row is marked SENT, stale-claim recovery may retry and deliver a duplicate. Enqueue idempotency prevents duplicate outbox rows, but it cannot guarantee exactly-once SMTP delivery. Before production, verify provider delivery logs, retry/backoff behavior, alerting for permanently FAILED messages, and document the duplicate-delivery behavior for support staff.

**SaaS:** one 30-day trial; expiry restriction with data preserved; period-start active employee billing; receipt not approval; seven-day grace; cancellation at paid-period end; no auto-delete.

## Critical E2E journeys
1. Onboarding -> setup -> branch/department -> employee -> invite/activate.
2. Employee leave request -> Manager approval -> balance/calendar -> notification.
3. Publish shift -> employee views -> clock in/out -> correction review.
4. Monthly attendance -> overtime approval -> compensation -> branch close -> Owner overview.
5. Trial -> payment request -> Super Admin approval -> subscription active.
6. Document upload -> HR review -> unauthorized download denied.
7. Termination -> account disabled -> future shifts reviewed -> history retained.

## Storage provider migration — release blocker

The current Compose stack and its initialization/backup scripts still depend on MinIO Community Edition images (`minio/minio` and `minio/mc`). The Docker Hub repositories are no longer available, and the current CI run failed before storage tests could start because the MinIO image pull was denied. The Quay mirror has also had anonymous-pull availability problems. Therefore, the current self-hosted storage stack is not reproducible on a clean machine and must not be described as verified or production-ready.

The live MinIO policy test was removed from CI so that an unavailable upstream image does not prevent the independent backend build and unit-test suite from running. This is not a passing storage integration test. CI currently validates the Compose syntax and shell-script syntax only.

Before local development or deployment, complete the following:

1. Select and document a maintained storage provider. Evaluate managed AWS S3 / Cloudflare R2 and self-hosted alternatives such as Garage. Do not select a provider based only on S3 API compatibility: verify the exact SDK operations, private bucket behavior, credentials model, lifecycle/versioning needs, backup/restore tooling, maintenance status, licensing and operational cost.
2. Do not adopt a replacement self-hosted server without reviewing its current security advisories and testing the authorization model. In particular, do not rely on bucket-policy restrictions if the provider does not enforce them consistently across PUT, multipart and POST upload paths.
3. Replace the MinIO service and initialization container in `docker/docker-compose.yml`; update `.env.example`, backend S3 endpoint/region/path-style settings, and remove obsolete MinIO root/application credential variables.
4. Replace `mc mirror` usage in `docker/backup.sh` and `docker/restore.sh` with the selected provider's supported transfer tool. Preserve timestamped backups, private access, checksums, restore confirmation and the existing destructive-restore safeguards.
5. Add CI integration coverage against the selected provider or a reproducible test service. Exercise the actual Spring Boot AWS SDK storage adapter for upload, download, delete, missing-object handling, transport failures and any multipart behavior used by the application. Verify that app credentials cannot administer the storage service or access unrelated buckets.
6. Test clean Compose startup, restart/idempotency, document upload/download/delete through WorkPulse, backup, and restore on an isolated environment. Record exact image/provider versions and test outcomes.
7. For an existing deployment, take and verify a complete database and object-store backup before changing providers. Copy objects without deleting the source, compare object counts and checksums, switch the endpoint only after verification, then retain the old copy until the restore drill succeeds.

These are developer/operator tasks and remain pending while the developer machine is unavailable. Do not mark the storage release gate complete until the application-level integration and isolated recovery checks pass. Never commit real credentials or paste them into chat/issues.

## Statutory payroll year-boundary guard

The statutory payroll engine must reject a missing effective-dated legal rule set, a rule whose `tax_year` differs from the payroll period year, and incomplete or internally inconsistent income-tax brackets (year, sequence, continuous bounds, rates and cumulative base-tax values). These checks prevent a prior year's tariff or a partially seeded new-year tariff from producing a plausible but incorrect net salary. The 2027 gross minimum wage (42,966.00 TL monthly / 1,432.20 TL daily) was published for 2027-01-01, but the repository intentionally does not seed a partial 2027 rule set while the complete applicable income-tax tariff and remaining statutory parameters are unavailable. Confirm the official tariff and all effective dates before adding the 2027 migration; obtain SMMM/legal review before production payroll use.

Official references checked on 2026-12-25:
- [Ministry of Labour and Social Security — 2027 minimum wage](https://www.csgb.gov.tr/tr/poco-pages/asgari-ucret)
- [Official Gazette — Minimum Wage Determination Commission Decision, 25 December 2026](https://www.resmigazete.gov.tr/eskiler/2026/12/20261225.pdf)
- [Revenue Administration — Income Tax Tariff (GVK Article 103)](https://gib.gov.tr/yardim-ve-kaynaklar/yararli-bilgiler/gelir-vergisi-tarifesi)

## Release gate
No P0 defects; all P1 journeys pass; backend unit/integration and frontend lint/build/component/E2E pass; tenant/branch/sensitive-data authorization tests pass; migrations work on clean/upgraded PostgreSQL; backup restore meets RPO 24h/RTO 8h; no committed secrets; production CORS/auth/storage verified; no core placeholder routes; OpenAPI current; KVKK/leave/overtime/retention legally reviewed.
