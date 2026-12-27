# Testing Strategy and Acceptance Criteria

## Current baseline
Backend contains JUnit 5/Mockito service tests across multiple modules plus PostgreSQL-backed Spring Boot migration/constraint tests in CI. Backend HTTP integration tests exercise workspace onboarding through employee invitation/activation, leave approval, shift/attendance, payroll, documents, subscription payment/activation/cancellation/expiry and employee offboarding/rehire against a running Spring Boot API and PostgreSQL. Payroll integration also verifies approved-overtime minute snapshotting, approval/payment, employee payslip access and monthly period close. Frontend CI runs Node-based regression tests for role navigation, JWT role decoding, authentication-session handling and API error normalization, followed by production build, preview-server route smoke checks, Playwright Chromium browser tests and lint. The majority of business Playwright scenarios still mock API responses and therefore do not validate backend persistence or server-side authorization. A separate backend-connected Playwright test now verifies workspace registration, MFA enrollment, MFA login and a successful authenticated dashboard API response against the running Spring Boot backend and PostgreSQL. Dedicated Vitest/React Testing Library component tests and broader browser-to-backend business journeys remain outstanding. This section distinguishes existing coverage from the target strategy below.

## Test layers
- Backend unit: JUnit 5 + Mockito.
- Backend integration target: Spring Boot Test against PostgreSQL; the current CI PostgreSQL-backed tests cover selected migrations and constraints, including V41 payroll, V42 shift/attendance/leave, V43 document/invitation, V44 employee-to-department/branch/manager relationships, V45 employment-period history, V46 effective-dated assignment history, V47 subscription billing snapshots, V48 shift notification support and V49 workspace owner full-name persistence. Integration tests reject a shift assigned across organizations, a correction for an attendance owned by another employee, a leave ledger entry whose employee/organization pair differs, a ledger entry linked to another employee's leave request, a document assigned across organizations and an invitation issued for an employee in another organization. `RepresentativeMigrationUpgradeIntegrationTest` creates a separate PostgreSQL database, migrates it to V40, seeds an existing organization, branch, department, active/inactive employees, linked user, shift, shift assignment, attendance, approved leave, paid payroll, payroll period and document metadata, then runs V41–V51. It verifies the final schema version, preservation of all seeded business records and important values, V50 `SHIFT` defaults for legacy employees, V51 Monday–Friday organization working days, current employment-period backfill, estimated legacy inactive period, active assignment-history snapshot, absence of fabricated inactive assignment history, V49 `users.full_name` support and the relevant tenant constraints. The test passed in Backend CI on `fc8408d` (1 test, 0 failures/errors). This is a representative automated fixture, not a rehearsal against a real customer database; a sanitized-copy upgrade and isolated restore remain manual release gates.
- API/security target: MockMvc + Spring Security Test, alongside the existing service-level authorization regression tests.
- Frontend component target: Vitest + React Testing Library.
- End-to-end target: Playwright.
- Static/build: Maven, npm lint/build.
Use PostgreSQL for DB-specific integration behavior; H2 is not an equivalent substitute.

## P0 security
- Cross-tenant read/update/delete denied, including reports, pagination and exports.
- Database composite foreign keys reject salary history, statutory payroll profiles and payroll adjustments whose employee and organization do not match; payroll adjustment source/target payroll references must belong to the same employee.
- V42 enforces employee/organization consistency for shift assignments and leave ledger entries, requires assigned shifts to belong to the same organization, and binds attendance corrections and leave-ledger usage entries to their owning employee.
- V43 enforces employee/organization consistency for documents and invitation tokens.
- V44 enforces same-organization employee relationships to departments, primary branches and optional direct managers. PostgreSQL integration tests reject each cross-organization relationship and verify the three constraints are installed.
- V45 creates employment periods, backfills one current period for existing active employees and marks legacy inactive termination dates as unknown/estimated. It enforces same-organization employee ownership, non-overlapping period date order and at most one current period. PostgreSQL integration tests reject cross-organization employment periods and verify the new constraints/index.
- V46 creates effective-dated branch/department/manager assignment history, enforces same-organization employee/branch/department/manager ownership and at most one current assignment. Active employees are backfilled with a clearly marked current-state snapshot; historical transitions before V46 are not fabricated. PostgreSQL integration tests reject cross-organization branch assignments and verify all constraints/indexes.
- V47 adds billing period boundaries and the employee-count snapshot fields to subscription payments. Employee count is calculated from employment periods as of the organization's local billing start date; unknown legacy termination dates are excluded. PostgreSQL integration tests verify the date-based count and conservative handling of unknown legacy periods.
- V48 adds shift notification support. The migration is included in the clean PostgreSQL-backed CI migration run.
- V49 adds nullable `users.full_name` to persist the workspace owner's registration name without creating a billable employee record.
- JWT userId/orgId/role mismatch rejected; disabled user and role change invalidate stale authority. Offboarding increments token version, revokes all refresh sessions, and refresh rotation rejects disabled users.
- Employee can access only own data.
- Manager actions restricted to explicitly assigned direct reports; branch/department membership alone grants no access. Salary denied absent explicit permission.
- Audit endpoints require audit permission.
- Document download rechecks current authorization.
- Super Admin has no implicit tenant data access.
- Invitation token is hashed, single-use, expiring and revocable.
- Refresh rotation invalidates prior token when implemented.

## Live leave API integration
- The unauthenticated request is expected to return HTTP 401. The API security chain now configures an explicit authentication entry point instead of relying on Spring Security's default 403 response.
- `LeaveApiIntegrationTest` starts the Spring Boot application on a random HTTP port with the `dev` profile and uses the real security filter chain against PostgreSQL-backed application startup. It verifies HTTP 401 for unauthenticated employee leave listing, leave submission, leave-balance access, and manager approval requests.
- The same integration suite seeds an isolated organization, manager, employee, branch, and department in PostgreSQL; signs both users in through `POST /api/v1/auth/login`; submits a sick-leave request through the employee HTTP endpoint; verifies the pending row and employee list; approves it through the manager HTTP endpoint; and verifies the persisted approval identity/status and employee notification.
- This is the first live HTTP/backend integration slice, not yet the full authenticated browser-to-database leave submission and manager approval journey. The mocked Playwright leave scenarios remain separate and must not be described as backend-connected E2E.

## Workforce HTTP integration: shift and attendance

`AttendanceApiIntegrationTest` starts the Spring Boot application on a random HTTP port and uses PostgreSQL-backed test data. A manager creates a shift and assigns it to an employee through the API with weekly recurrence across five occurrences. The employee retrieves the five persisted assignments through the own-schedule endpoint, then checks in before the upcoming shift and checks out through self-service endpoints. The test verifies the persisted recurring assignments, employee schedule visibility, scheduled start/end copied onto the attendance record and completed attendance persistence. This verifies the backend HTTP-to-database path; it does not yet drive the workforce UI.

## Payroll HTTP integration

`PayrollApiIntegrationTest` now starts with a completed attendance record containing scheduled shift boundaries. The employee submits a correction through the HTTP API; an Admin approves it; the test verifies corrected working minutes and recalculated overtime are persisted and the overtime state returns to `PENDING`. The Admin separately approves overtime, after which payroll creation snapshots the corrected approved overtime minutes alongside the statutory calculation. The test then approves and pays payroll, closes the monthly period, and authenticates as the employee to retrieve the employee's own payslip. It asserts the final persisted payroll status is `PAID` and the period status is `CLOSED`. This is a real security-filter/PostgreSQL HTTP workflow. The fixture uses a test-generated privileged JWT for Admin requests; the employee session is obtained through the login API.

## Leave service authorization regression tests
- Manager leave-list requests must use the direct-report-and-organization repository query; the general organization-wide query must not be used for a Manager.
- An employee attempting to cancel another employee's leave request in the same organization receives a not-found response; no leave mutation or balance-ledger reversal is performed.

## Domain matrix
**People:** employee without login; owner without employee; optional contact email; invite expiry/resend/revoke; employment-period creation, offboarding, rehire, disabled-account reactivation with password reset, estimated legacy termination dates and same-tenant relations. Effective-dated branch/department/manager assignment changes create dated history rows; same-day edits update the current row to avoid zero-length periods. Offboarding closes the current assignment and rehire creates a new assignment.

**Leave:** pending/rejected no deduction; approval posts exactly one ledger transaction; cancellation reversal; concurrent approval; employee-row pessimistic locking serializes annual-balance reads and mutations for approval, reversal, adjustment and balance initialization; policy snapshot; overlap/weekend/holiday/hourly/shift/overnight; approver scope. Service tests verify the lock is acquired before annual ledger reads/writes; PostgreSQL concurrency behavior remains part of integration verification.

**Scheduling:** overlap/double booking; overnight and recurring shifts; leave conflict; bulk assignment errors; planned-time snapshot; Manager direct-report scope for assigning, updating, cancelling and reading employee shifts; standard-hours org without shift assignments. A regression test now verifies a Manager cannot assign a shift to an employee outside their direct reports.

**Attendance:** principal-derived employee identity; one open session; valid break sequence; multiple breaks/overnight; missing checkout incomplete; correction preserves events; schedule-based approved overtime; UTC/timezone.

**Compensation/period close:** effective salary history; base + approved additions - approved deductions; no unapproved overtime; Manager salary denied; employee own published summary; closed period immutable; approved correction; branch and Owner views consistent.

**Documents/notifications:** size/type validation; private storage; out-of-scope download denied; access log; own-notification scope; outbox idempotency including concurrent duplicate enqueue; email failure doesn't roll back; retry/backoff and stale-claim recovery observable. Service tests cover successful delivery state, retry scheduling, permanent failure at five attempts and invocation of stale-claim release. These use mocked repository/SMTP dependencies; PostgreSQL multi-worker locking and live SMTP delivery remain unverified.

Email delivery is intentionally at-least-once, not exactly-once: if the SMTP provider accepts a message and the process crashes before the outbox row is marked SENT, stale-claim recovery may retry and deliver a duplicate. Enqueue idempotency prevents duplicate outbox rows, but it cannot guarantee exactly-once SMTP delivery. Before production, verify provider delivery logs, retry/backoff behavior, alerting for permanently FAILED messages, and document the duplicate-delivery behavior for support staff.

**SaaS:** one 30-day trial; expiry restriction with data preserved; period-start active employee billing snapshot based on employment periods; receipt not approval; seven-day grace; cancellation at paid-period end; no auto-delete. Tests cover immediate and scheduled snapshot capture, and PostgreSQL verifies that estimated legacy termination dates are not counted as verified employment.

## Document and subscription HTTP integration

`DocumentSubscriptionApiIntegrationTest` starts the Spring Boot application on a random HTTP port and uses PostgreSQL-backed tenant fixtures. It uploads a PDF through the multipart endpoint, verifies persisted document metadata, downloads the bytes as an administrator, confirms an employee can access the document list but cannot download another employee's document, verifies the denied response has no attachment header, and deletes the document through the API. The test explicitly selects the local storage adapter; LocalStack separately verifies the S3-compatible storage adapter.

The same class submits a manual subscription payment as an organization admin, verifies the organization's payment history, lists pending payments as a Super Admin, approves the exact amount, and verifies the subscription becomes active with period boundaries and the employee-count snapshot persisted. It also schedules cancellation without cutting off access before period end, verifies cancellation at period end, transitions an expired trial to EXPIRED, and asserts the subscription filter blocks workspace dashboard access with HTTP 402.

## Critical E2E journeys
The CI browser suite currently covers required login fields, native email-format validation, protected-route redirection, mocked successful login/dashboard navigation, employee leave submission and manager leave approval in Chromium. API responses are mocked, so these tests verify frontend workflows only, not backend persistence, business rules or server-side authorization.

Separate live HTTP/PostgreSQL integration tests cover leave, shift/attendance, payroll, documents and subscription payment activation; they are backend API vertical slices, not browser-to-backend E2E.

1. Onboarding -> setup -> branch/department -> employee -> invite/activate. **Employee create/invite/activate is covered by `EmployeeLifecycleApiIntegrationTest`; organization registration/setup-to-first-dashboard and full browser-to-backend E2E remain outstanding.**
2. Employee leave request -> Manager approval -> balance/calendar -> notification. **Backend HTTP/PostgreSQL integration covered.**
3. Publish shift -> employee views -> clock in/out -> correction review. **Shift assignment and check-in/out covered; correction review and browser flow remain.**
4. Monthly attendance -> overtime approval -> compensation -> branch close -> Owner overview. **Payroll create/snapshot/approve/pay/own-payslip covered; complete overtime-to-close workflow remains.**
5. Trial -> payment request -> Super Admin approval -> subscription active -> cancellation scheduled -> period end -> workspace access blocked. **Payment, activation, cancellation, expiry and access restriction verified through HTTP/PostgreSQL.**
6. Document upload -> HR review -> unauthorized download denied. **Backend HTTP/PostgreSQL integration covers upload, metadata, authorized list/download, cross-employee denial and deletion.**
7. Termination -> account disabled -> rehire -> new employment period -> fresh activation invitation -> password reset/reactivation. **Backend HTTP/PostgreSQL vertical integration verified by `EmployeeLifecycleApiIntegrationTest`; full browser-to-backend E2E and future-shift review remain outstanding.**

### Employee relationship tenant integrity

Migration V44 adds composite foreign keys for employee-to-department, employee-to-branch and employee-to-manager relationships. V46 extends the same-organization ownership checks to employee assignment history and its branch, department and manager references. The PostgreSQL migration integration suite verifies that inserting an employee with a department, branch or manager from another organization is rejected. These database constraints complement, but do not replace, backend tenant-scoped authorization and repository queries. The bounded MVP tenant-isolation baseline is considered closed after the reviewed module-boundary pass, targeted negative tests and successful backend/frontend CI on `dd26b32405c768d13ba78e8d96c0cf899227e87f`. This closure is not a claim of exhaustive API fuzzing or backend-connected E2E; those remain separate roadmap items. Reopen the baseline only for a new reproducible defect or a changed access path.

## Tenant context lifecycle

The JWT authentication filter clears any stale `TenantContext` before request processing and clears the request's tenant value again in `finally`, including requests without a Bearer token and requests where downstream processing throws. `JwtAuthenticationFilterTest.clearsStaleTenantContextWhenRequestHasNoBearerToken` verifies that a pre-existing thread-local tenant value is absent before the downstream chain executes and remains cleared afterward. The valid-token test verifies that the current request receives the tenant identity revalidated from the database and that it is removed after the chain completes. This protects pooled servlet threads from carrying tenant identity into a later request.

## CSV export safety

Organization export CSV values must remain safe when opened in spreadsheet applications. Formula-like text beginning with `=`, `+`, `-` or `@` must be neutralized even when preceded by whitespace or a byte-order mark. Numeric values remain numeric. A regression test covers a tab/space-prefixed formula-like organization name.

## S3 storage adapter unit coverage

The S3 adapter unit tests verify upload bucket/key/content type/content length, download and delete bucket/key selection, missing-object error translation, transport failures, content validation rejection and path-traversal key rejection before network access. They use a mocked AWS SDK client for error-path coverage. A separate CI integration test starts LocalStack with its S3 service and performs real S3-compatible upload/download/delete and checks missing-object translation. Another CI integration test starts Mailpit and sends a real SMTP message through JavaMailSender, then confirms it arrived through Mailpit's API. These establish S3-compatible adapter behavior and SMTP transport delivery, but not live R2 credentials, R2 account policy, production SMTP reputation/deliverability or backup/restore correctness.

## S3-compatible storage deployment and verification — release blocker

The production Compose stack now uses the existing AWS SDK v2 S3 adapter and targets Cloudflare R2 by default. R2 documents compatibility with S3 SDKs, an account-specific endpoint, bucket-scoped Object Read & Write API tokens and the `auto` region. The application adapter already enables path-style addressing and sets AWS SDK request checksum calculation to `WHEN_REQUIRED`: AWS SDK Java 2.30+ otherwise adds a default CRC32 request checksum, while R2's compatibility matrix does not list the PutObject checksum-algorithm request headers as implemented. The repository contains no R2 account credentials and CI does not connect to a live bucket; this is a configuration migration, not a completed provider integration or recovery drill.

Official provider references:
- [Cloudflare R2 S3 setup and credentials](https://developers.cloudflare.com/r2/get-started/s3/)
- [Cloudflare R2 S3 API compatibility matrix](https://developers.cloudflare.com/r2/api/s3/api/)
- [Cloudflare R2 authentication and API tokens](https://developers.cloudflare.com/r2/api/tokens/)

Before running the production stack:

1. Create a private R2 bucket named for the deployment. Create an R2 API token with Object Read & Write permission scoped only to that bucket. Do not grant account administration permissions to the application token.
2. Copy `.env.example` to `.env`; set the real account endpoint (`https://<ACCOUNT_ID>.r2.cloudflarestorage.com`), bucket name, access key ID and secret access key. Keep the bucket private; never enable public access for employee documents.
3. Install AWS CLI v2 on the host used for backup and restore. The scripts read the trusted root `.env` file and use the configured endpoint; the AWS CLI is not required inside the backend container.
4. Start PostgreSQL and the backend with Compose. The backend uses `STORAGE_PROVIDER=s3`, `S3_REGION=auto`, the configured endpoint and bucket-scoped AWS credentials.
5. Through WorkPulse, upload, download and delete a representative document. Verify a missing object maps to the expected application error and verify the scoped token cannot access a different bucket or administer the account.
6. Run `bash docker/backup.sh`; verify `workpulse.dump.sha256`, the generated `documents.sha256` manifest and that the timestamped `documents/` directory contains the expected objects. Restore to an isolated bucket/database with `bash docker/restore.sh YYYYMMDDTHHMMSSZ`; the script must reject a modified database dump or document object before asking for restore confirmation. Also verify that a genuinely empty document backup restores successfully, that deleting its manifest while leaving document files causes an early rejection, and that adding an unlisted file to an otherwise valid backup is rejected. Verify document counts and checksums, and confirm the script's `--delete` sync behavior removes objects absent from the selected backup.
7. For an existing MinIO deployment, stop writes and take a verified database and object-store backup before migration. Copy all objects to R2 without deleting the source, compare object counts and per-object checksums, switch the endpoint only after verification, and retain the old copy until the isolated restore drill succeeds.

The scripts use AWS CLI `s3 sync`; they do not create buckets or configure provider-side retention. Configure lifecycle/retention separately in the provider dashboard/API after legal retention requirements are approved. R2's S3 compatibility matrix must be checked before relying on S3 features beyond the application's current PutObject/GetObject/DeleteObject and CLI sync operations. On the current branch head, CI validates Compose interpolation and shell syntax, starts LocalStack S3 and Mailpit, runs S3-compatible object and SMTP transport integration tests, completes backend build/unit/PostgreSQL migration tests and frontend regression/build/lint/smoke checks. It does not validate live R2 credentials, provider account policy, production data migration or recovery. Never commit real credentials or paste them into chat/issues.

## Statutory payroll year-boundary guard

The statutory payroll engine must reject a missing effective-dated legal rule set, a rule whose `tax_year` differs from the payroll period year, and incomplete or internally inconsistent income-tax brackets (year, sequence, continuous bounds, rates and cumulative base-tax values). These checks prevent a prior year's tariff or a partially seeded new-year tariff from producing a plausible but incorrect net salary. The 2027 gross minimum wage (42,966.00 TL monthly / 1,432.20 TL daily) was published for 2027-01-01, but the repository intentionally does not seed a partial 2027 rule set while the complete applicable income-tax tariff and remaining statutory parameters are unavailable. Confirm the official tariff and all effective dates before adding the 2027 migration; obtain SMMM/legal review before production payroll use.

Official references checked on 2026-12-25:
- [Ministry of Labour and Social Security — 2027 minimum wage](https://www.csgb.gov.tr/tr/poco-pages/asgari-ucret)
- [Official Gazette — Minimum Wage Determination Commission Decision, 25 December 2026](https://www.resmigazete.gov.tr/eskiler/2026/12/20261225.pdf)
- [Revenue Administration — Income Tax Tariff (GVK Article 103)](https://gib.gov.tr/yardim-ve-kaynaklar/yararli-bilgiler/gelir-vergisi-tarifesi)

## Release gate
No P0 defects; all P1 journeys pass; backend unit/integration and frontend lint/build/component/E2E pass; tenant/branch/sensitive-data authorization tests pass; migrations work on clean/upgraded PostgreSQL; backup restore meets RPO 24h/RTO 8h; no committed secrets; production CORS/auth/storage verified; no core placeholder routes; OpenAPI current; KVKK/leave/overtime/retention legally reviewed.
