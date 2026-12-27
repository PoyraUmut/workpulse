# MVP Finalization and Release Checklist

**Status:** go-live execution only; scope frozen  
**Binding remaining-work list:** [GO_LIVE_REMAINING_25.md](GO_LIVE_REMAINING_25.md)  
**Rule:** the eight weighted items in that document are the only permitted remaining work. Do not reopen completed security, payroll or workforce-planning implementation; do not add unrelated features.  
**Baseline:** `main` at code-bearing verification commit `fc8408d`  
**Working branch:** `main`  
**Last reviewed:** 2026-12-26

This document is the single execution checklist for taking the existing WorkPulse implementation from pre-MVP to a controlled pilot release. It does not replace the product scope or module documentation. If a checklist item is marked deferred, the feature must not be represented as production-verified.

## Product completion rule

WorkPulse is a modular-monolith HR/workforce SaaS for 10–100 employee companies, including both office and shift-based teams. The goal is a coherent, usable MVP, not a feature catalogue. Preserve the current architecture and completed modules. Do not add microservices, Redis/RabbitMQ, native apps, recruitment, performance-review expansion, e-signature, OCR, or unrelated features during MVP finalization.

The 2026 statutory payroll scope is frozen. Fix reproducible calculation or workflow defects only. Keep 2027 payroll unavailable until the complete applicable official parameter set is implemented and reviewed by a qualified payroll professional. The internal payslip is not an official declaration or legal certification.

The bounded MVP authentication and tenant-isolation baseline is closed. Do not reopen general security hardening without a reproducible defect or changed access path. Continue the separate release tests for live integrations, operational recovery and business journeys.

## Current verified baseline

- All implementation work is consolidated on `main`; PR #2 (`development/workpulse-mvp` → `main`) was squash-merged on 2026-12-26 at `cfdc9cf`. PRs #1 and #11 were also merged into `main`.
- The PR #2 head `c29383c` passed both Backend CI and Frontend CI. The latest code-bearing verification commit `fc8408d` passed Backend CI (319 tests, zero failures), the backend-connected registration/MFA/dashboard Playwright test, and Frontend CI. CI includes Docker Compose validation, PostgreSQL-backed backend tests, LocalStack S3 and Mailpit integration checks, frontend build/lint and Playwright browser tests.
- Flyway schema: V1–V51. V48 adds shift notification support; V49 persists the workspace owner's full name.
- Development should continue directly on `main`; do not create feature branches or PRs for routine work.
- Existing automated coverage includes backend service tests, selected PostgreSQL migration/constraint tests, frontend Node regression tests, production build/lint, route smoke checks and Playwright browser checks.
- Authenticated leave, shift/attendance and payroll workflows have PostgreSQL-backed HTTP vertical integration tests. The shift test persists manager-created assignments and employee check-in/out; the payroll test persists a statutory snapshot and verifies approval, payment and employee payslip access.
- The existing Playwright leave/login scenarios still mock API responses. A separate backend-connected Playwright scenario now verifies workspace registration, MFA enrollment, MFA login and a successful authenticated dashboard API response against the running backend and PostgreSQL.
- The S3 adapter now passes a LocalStack-backed S3 compatibility test in CI, including upload/download/delete and missing-object handling. CI also sends a real SMTP message through Mailpit. No live R2 account, production SMTP provider, production deployment or isolated restore drill has been verified.
- The repository is pre-MVP and must not be described as production-ready.

The former approximate 75% estimate is superseded by the weighted 25% go-live checklist in [GO_LIVE_REMAINING_25.md](GO_LIVE_REMAINING_25.md). That checklist is authoritative and sums to exactly 25 percentage points. No work outside it is authorized unless a reproducible P0/P1 defect is found or the user explicitly approves new scope.

## Execution order

### F-01 — Reconcile product contract and release documentation

**Status:** completed on `main`. The canonical branch, migration baseline, security boundary, completed employee lifecycle integration coverage and remaining release gates have been reconciled across CURRENT_STATE, ROADMAP, TESTING, DATABASE, ARCHITECTURE and README. Reopen only when code or product scope changes.

- Keep one canonical release checklist and make CURRENT_STATE, ROADMAP, PRODUCT, DOMAIN, DATABASE and TESTING agree.
- Record Manager MVP access as direct-report-only. Branch and department are employee attributes and filters, not additional authorization grants in this release. A branch/department-scoped manager model is a future product change requiring explicit implementation and tests.
- Distinguish the closed tenant-isolation baseline from remaining backend-connected E2E coverage.
- Current verification baseline is consolidated on `main`; the latest code-bearing verification commit is `fc8408d`. Flyway migrations are V1–V51.
- Keep the 2026 payroll scope frozen and 2027 calculation fail-closed.

**Acceptance:** documentation has one consistent description of the actual branch behavior, schema and release blockers.

### F-02 — Close remaining code-level MVP workflow gaps

**Status:** partially complete; employee department editing, offboarding session revocation, employment-period/rehire workflow, effective-dated assignment history and workspace onboarding defaults are implemented. Onboarding now persists owner full name and provisions a 30-day trial, `Merkez` branch, `Genel` department, Turkish settings, `Europe/Istanbul` timezone and TRY currency. A PostgreSQL-backed HTTP test verifies workspace creation through employee creation, invitation and activation. Effective-dated branch/department/manager assignment history is recorded from V46 onward; pre-V46 transitions cannot be reconstructed. The first real browser login/dashboard is verified in CI. The monthly workforce plan is implemented and CI-verified with branch, department, work-mode and employee filters; live office/shift pilot and month-close scenarios remain open.

- Workspace registration through organization defaults, branch/department provisioning, employee creation, invitation and activation is covered by `OnboardingApiIntegrationTest`. The first authenticated browser dashboard is verified by `backend-connected.spec.js`; broader organization setup UX and employee/leave/workforce journeys still need browser-to-backend coverage.
- Employee profile editing includes primary department, branch and manager selection; inactive departments are rejected. Offboarding records an end date/reason, disables the linked user, increments token version and revokes refresh sessions. Employment periods are persisted from initial hire; rehire closes the previous period, creates a new period and issues a fresh invitation. Invitation activation re-enables only the same disabled employee account after the employee sets a new password. API and UI expose both employment and assignment history. Pre-V46 assignment transitions cannot be reconstructed; active employees receive a clearly marked migration snapshot.
- Review manager direct-report authorization consistently across team, leave, shift, attendance and documents. Employees must never be able to submit actions for another employee; managers must never act outside their direct reports.
- Weekly recurring shift assignment across five occurrences, employee schedule visibility and schedule-linked attendance are now verified through HTTP/PostgreSQL integration. The Admin monthly workforce report is implemented and CI-verified for standard-hours and shift-based teams, including leave, attendance, staffing gaps and filters. Still verify the complete monthly publish/close workflow with both shift-based and standard-hours office pilot scenarios; a standard-hours customer must not be forced to create shift assignments.
- Review attendance-to-payroll handoff, approved overtime snapshot, monthly close and employee payslip visibility as one workflow.
- Review document upload/download/delete behavior and storage failure compensation.
- Verify the approved subscription payment records period start/end and snapshots the number of employees employed on the organization-local billing start date. Future periods are captured by the scheduled worker.
- Review subscription trial expiry, manual payment submission/review, grace period, cancellation and export behavior.
- Remove or clearly label any placeholder route that is part of the committed MVP. Non-MVP routes may remain deferred and must not appear as available product features.

**Acceptance:** each core journey has a documented API contract, UI path, authorization checks, negative tests and persisted-state assertions. No mocked test is counted as proof of backend persistence.

### F-03 — Backend-connected integration and E2E coverage

**Status:** partially complete. All seven critical journeys have PostgreSQL-backed HTTP vertical slices. Workspace onboarding verifies organization, owner, trial, defaults, employee creation/invitation/activation; leave verifies employee submission, manager approval and notification; shift/attendance verifies assignment and check-in/out; payroll verifies statutory snapshot, approval/payment, employee payslip and period close; documents verify upload/download/authorization/deletion; subscription verifies payment review/activation/cancellation/expiry; employee lifecycle verifies offboarding, session invalidation, rehire and reactivation. The payroll HTTP integration drives attendance correction, Admin approval, overtime recalculation/approval and payroll snapshotting. A backend-connected Playwright test verifies workspace registration, MFA setup/login and the authenticated dashboard API. The monthly workforce report is implemented with four filters and passes CI. Remaining: broader browser-to-backend business journeys, full monthly publish/close and office/shift pilot scenarios, representative-data migration rehearsal and live operational checks. Backend CI passes 319 tests with zero failures and the backend-connected browser test passes; Frontend CI passes.

Add repeatable CI tests using PostgreSQL and a running Spring Boot API. Prefer vertical slices that verify persisted state and notifications. Remaining order:

1. Organization registration/setup -> branch/department -> employee -> invitation/activation.
2. Employee leave request -> direct manager approval -> balance ledger -> notification.
3. Shift assignment -> employee schedule view -> attendance check-in/out -> correction request -> manager approval -> recalculated overtime approval -> payroll snapshot is now covered by one PostgreSQL-backed HTTP integration test.
4. Payroll creation -> statutory snapshot -> approval/payment -> employee own payslip and monthly period close remain covered by the existing payroll integration test.
5. Document upload -> authorized list/download -> cross-employee and unauthorized-role denial.
6. Trial -> payment request -> Super Admin review -> active subscription -> cancellation/expiry restrictions.
7. Employee offboarding -> recorded employment period end -> rehire -> new employment period -> new activation invitation -> password reset/reactivation.

Use isolated tenant fixtures. Assert both success and denial paths, not just HTTP status. Avoid brittle tests that depend on wall-clock dates; use a controlled clock where the current code supports it, otherwise make the time assumptions explicit.

**Acceptance:** all seven critical journeys have PostgreSQL-backed HTTP vertical coverage; attendance correction/overtime approval is connected through to payroll. One real browser-to-backend journey now verifies registration through first authenticated dashboard. Do not call the entire suite fully end-to-end: most business Playwright scenarios still mock API responses. Remaining: broader browser-to-backend journeys and full monthly workforce workflows.

### F-04 — Migration upgrade safety

**Status:** CI fixture completed and verified; real historical-database rehearsal remains deferred. `RepresentativeMigrationUpgradeIntegrationTest` creates a separate PostgreSQL database, migrates it to V40, seeds representative organization, branch, department, active/inactive employee, linked-user, shift, shift assignment, attendance, approved leave, paid payroll, payroll period and document metadata records, then runs the real Flyway chain through V51. It asserts the V51 schema, preservation of each seeded business record and key values, V50 legacy employee work-mode defaults, V51 working-week defaults, employment-period and assignment-history backfills, owner full-name support and the V41–V46 tenant constraints. The exact test passed in Backend CI on `fc8408d` (1 test, 0 failures/errors). This does not prove a customer's actual historical database, a sanitized production copy, or backup/restore.

- Keep clean-database migration installation in CI.
- Keep the V40→V51 CI fixture and its representative legacy business records green; do not weaken or replace its preservation assertions.
- When the user has computer/server access, take a verified backup, restore a sanitized copy into an isolated PostgreSQL environment, run the production upgrade procedure from its actual Flyway version to V51, and compare row counts, relationships, historical payroll snapshots and application-level reads. Never test on the only copy of production data.
- Assert row counts, key relationships, historical payroll snapshots, tenant constraints and indexes after upgrade.
- Never edit an already-applied migration; add a new sequential migration only when code requires a schema change.

**Acceptance:** clean install and the representative V40→V51 CI upgrade pass on PostgreSQL 17. The separate customer-data rehearsal and isolated backup/restore remain a manual release gate and must not be reported as complete until executed.

### F-05 — Real provider and production environment verification

**Status:** partially implemented in code; live provider and host verification deferred until the user can access their computer and provider accounts. The backend container is configured to run non-root with a health check, read-only root filesystem, bounded temporary storage/logs, dropped capabilities and no-new-privileges. Production logging uses stdout. A sample Nginx TLS reverse-proxy configuration and Spring forwarded-header support are committed; the frontend remains a separate deployment. Docker image build, Nginx syntax validation and host-level health/TLS checks remain outstanding.

- Provision a private Cloudflare R2 bucket and bucket-scoped Object Read & Write token.
- Configure endpoint, bucket and credentials using the local ignored `.env`; never commit or paste secrets.
- Run application upload/download/delete tests and verify that the token cannot access another bucket or administer the account.
- Configure a real transactional SMTP provider; verify invitation, leave, shift and subscription emails, retry/backoff, permanent failure alerting and duplicate-delivery behavior.
- Verify production CORS, TLS/reverse proxy, health checks, database connection limits, secret separation and log redaction.

**Acceptance:** live provider checks pass in an isolated environment and no real credential is present in Git history/current files.

### F-06 — Backup, restore and operations

**Status:** code and CI integration proof complete; live scheduling, off-site replication and production restore rehearsal deferred. Backup stops the backend during snapshot creation, archives PostgreSQL and R2 document objects, encrypts the archive with GnuPG AES-256, records SHA-256 manifests and removes plaintext contents. Restore decrypts to a temporary directory, verifies checksums/manifests and requires explicit confirmation; older unencrypted backup folders remain supported. The Backup Restore Validation workflow (`2f34f63`, run `52032926820`) successfully created an encrypted backup against PostgreSQL + LocalStack S3, mutated database and object data, restored both, verified deletion of a post-backup object, and rejected a corrupted encrypted archive. This CI integration proof is not a production-host restore drill.

- Install AWS CLI v2 and GnuPG on the host used for backups; configure a high-entropy `BACKUP_ENCRYPTION_PASSPHRASE` in the ignored `.env` and store an offline copy separately.
- Install and enable the example systemd service/timer in `docker/workpulse-backup.service.example` and `docker/workpulse-backup.timer.example`; adjust the deployment path first, then verify timer execution and journal logs.
- Replicate completed encrypted backups to a separate/off-site destination.
- Define and configure approved retention/lifecycle rules.
- Restore a selected backup to an isolated PostgreSQL database and isolated bucket.
- Verify object counts, database records and SHA-256 manifests.
- Record measured recovery time and prove RPO <= 24h / RTO <= 8h.
- Add operational monitoring, alert ownership, incident steps and credential-rotation runbook.

**Acceptance:** a documented successful isolated restore drill on the target-like host and monitored backup schedule. CI LocalStack/PostgreSQL integration success is necessary code-level evidence but does not satisfy the production-host restore gate. The operations procedure is documented in `docs/operations/PRODUCTION_OPERATIONS.md`; real alert delivery and operator rehearsal remain open.

### F-07 — Legal, privacy and pilot gate

**Status:** deferred until an authorized reviewer and pilot organizations are available.

- Have a qualified Turkish payroll professional review supported 2026 statutory fixtures and the limits of the supported profile set. Do not enable 2027 payroll without complete official rules and review.
- Review KVKK roles, notices, lawful basis, data-subject requests, retention/deletion schedule, employee document access and incident handling with qualified counsel.
- Review leave, working-time, overtime and record-retention policies with qualified professionals.
- Run a pilot with at least one standard-hours office organization and one shift-based organization.
- Capture operational defects and fix P0/P1 issues before broad release.

**Acceptance:** written review outcomes, pilot sign-off and no open P0/P1 release defects.

## Work that requires the user's computer — explicitly deferred

Do not ask the user to perform these steps until they confirm computer access is available. Keep them here so none are lost.

1. Pull the latest `main` branch and install the required JDK 21, Docker Desktop/WSL2 and Node version if not already present.
2. Copy `.env.example` to the ignored root `.env`; fill only locally with database, JWT, MFA key, exact frontend CORS origin, SMTP and R2 values.
3. Generate a new independent JWT secret and a Base64-encoded 32-byte MFA encryption key. Do not reuse sample values.
4. Install AWS CLI v2 on the host and configure access using the R2 endpoint and bucket-scoped credentials.
5. Create/verify the private R2 bucket and perform upload, download, delete and wrong-bucket denial tests.
6. Run the local clean install and full backend/frontend test commands from README.
7. Test a representative existing database upgrade and perform an isolated restore; never run restore against the only copy of real data.
8. Configure daily encrypted/off-site backup scheduling and retention.
9. Verify real SMTP delivery and failure/retry behavior.
10. Apply and validate `docker/nginx-workpulse.conf.example` with the real API domain/certificates, review DNS/TLS/reverse proxy and exact CORS origin, verify the backend container health check and ensure backend/PostgreSQL host ports are not publicly exposed.
11. Complete payroll/SMMM, KVKK and working-time reviews; then run office and shift-company pilot scenarios.

## Release decision

Do not merge or deploy solely because CI is green. A pilot release requires F-01 through F-04 complete, no P0/P1 code defects, current backend/frontend CI green, and an explicit record of any accepted pilot limitation. A public production release additionally requires F-05 through F-07 complete.

At every implementation checkpoint, report:
- verified completed scope;
- outstanding scope;
- tests actually run and their result;
- tests not run and why;
- manual steps deferred to the user;
- progress percentage only when the accepted scope milestone changes.
