# Current Repository State

**Code baseline:** `main` at `16b2dd6` (2026-12-26). PRs #1, #2 and #11 are merged into `main`; routine implementation is consolidated on `main`. The code-bearing commit passed Backend CI (315 tests, zero failures) and Frontend CI. Subsequent documentation-only updates have also passed both workflows. CI includes PostgreSQL, LocalStack S3, Mailpit and Playwright checks. Flyway migrations are V1–V48. This is an active MVP finalization baseline, not a production release; no live provider or production deployment has been verified.

## Overall status

**Pre-MVP / active development. Not production-ready.** Estimated MVP delivery progress: **approximately 75% complete / 25% remaining**. This is a scope-based estimate, not a line-of-code metric: core HR workflows and most user-facing modules are implemented, while backend-connected browser journeys, representative migration upgrades, live provider integrations and production recovery/operations still account for substantial unfinished work. The estimate should move only when roadmap exit criteria are verified.

## Technology and structure

- Java 21, Spring Boot 3.5.16, Maven; package-by-feature modular monolith.
- PostgreSQL 17, Spring Data JPA, Flyway migrations V1–V48 on `main`.
- React 19, Vite 8, React Router 7, Redux Toolkit, TanStack Query, Axios and Tailwind CSS.
- Shared PostgreSQL database with organization-scoped tenant ownership.
- OpenAPI/Swagger at `/swagger-ui` and `/api-docs`.
- Docker Compose provisions PostgreSQL and the backend. Document storage uses a private S3-compatible bucket; the selected deployment target is Cloudflare R2, configured through endpoint, region, bucket and bucket-scoped credentials in the root `.env` file.

## Implemented product areas

- Organization onboarding, organization settings, branches and departments.
- Employee management, invitations/activation/renewal, manager relationships and offboarding. Offboarding now disables the linked account, increments its token version and revokes all refresh sessions; disabled accounts cannot rotate refresh tokens. Employee profile edits update the primary department as well as branch/manager; inactive departments are rejected for new assignments. Employment periods are now persisted from hire through termination and a rehire creates a new period; the API and employee workspace expose the history. Branch/department/manager assignment changes are now recorded with effective dates from V46 onward; pre-V46 transitions cannot be reconstructed and active employees receive a clearly marked legacy snapshot.
- Leave requests, manager/admin approval, cancellation, working-day and holiday calculations, annual leave ledger and balance adjustments. Regression tests enforce Manager direct-report-only leave listing and prevent employees from cancelling another employee's request.
- The stateless API security chain returns HTTP 401 for unauthenticated requests through an explicit authentication entry point.
- A live HTTP integration test boots the Spring application on a random port and verifies unauthenticated leave listing/submission, balance access, and manager approval are rejected by the real security chain. It also seeds PostgreSQL-backed employee/manager accounts, authenticates through the login API, submits an employee sick-leave request, approves it through the manager API, and verifies persisted status/approver identity plus employee notification. This is a backend HTTP-to-database vertical integration test, not a browser/UI E2E test.
- Annual leave ledger operations now take a PostgreSQL pessimistic write lock on the employee row before checking or changing the yearly balance. Approval deductions, cancellation reversals, balance adjustments and lazy allocation are serialized per employee to prevent concurrent requests from spending the same balance. Service regression tests cover lock-before-ledger access; verify PostgreSQL behavior in CI.

- Shift templates and employee assignments, recurrence, overnight shifts, overlap protection, history-preserving edit/cancel.
- Attendance check-in/out, break tracking, shift-aware lateness/early departure/overtime, approval, correction requests and authorized recovery. Check-in rejects a second attendance record for the same employee/work date, including after a prior check-out, before reaching the database unique constraint. `AttendanceApiIntegrationTest` now verifies through real HTTP and PostgreSQL that a manager can create/assign a shift and the employee can clock in/out, with persisted assignment and attendance assertions.
- Payroll creation, effective-dated salary history, approved adjustments, overtime-minute snapshots, approval/payment, monthly period close and employee/manager own-payroll view. `PayrollApiIntegrationTest` verifies HTTP payroll creation, statutory snapshot persistence, approval, payment and employee own-payslip retrieval against PostgreSQL.
- Turkish statutory payroll calculation foundation and employee statutory profile.
- Employee document workspace with role/category restrictions, signature/type validation, local and S3-compatible storage. A PostgreSQL-backed HTTP integration test now verifies multipart upload, metadata persistence, authorized download, employee list access, denial of another employee's document without returning an attachment, and authorized deletion.
- Employee lifecycle now has a PostgreSQL-backed HTTP integration test covering employee creation, invitation, activation, offboarding, account disablement/session invalidation, rehire, a second activation and preservation of two employment periods. Together with leave, shift/attendance, payroll, document and subscription tests, six of the seven critical API journeys have at least one HTTP/PostgreSQL vertical slice; three currently meet their listed API-level journey flow. This is not browser-to-backend E2E. In-app notifications, email outbox foundation, support tickets, subscription trial/manual payment review and owner-only organization export are implemented. A separate PostgreSQL-backed HTTP integration test verifies admin payment submission/history, Super Admin review/approval, subscription activation, period dates and the organization-local employee-count snapshot.

## Deployment and operations

- A root `.env.example` documents required production database, SMTP, JWT, MFA encryption, CORS and bucket-scoped S3-compatible credentials; example placeholders must be replaced before deployment. The README documents generating the MFA key as Base64 of exactly 32 random bytes.
- Compose no longer depends on MinIO images or a storage initialization container. The deployment target is Cloudflare R2 through the existing AWS SDK S3 adapter. CI now starts temporary LocalStack S3 and Mailpit servers and exercises real S3-compatible upload, download, private-object denial, delete, missing-object behavior and SMTP transport delivery; it still does not connect to a live R2 account or a production SMTP provider. The R2 bucket and a bucket-scoped Object Read & Write API token must be provisioned manually. Host-side backup/restore requires AWS CLI v2. Provider credentials, bucket existence, live document operations and recovery remain unverified until a real account and isolated environment are configured.
- Manual timestamped backup and confirmation-guarded restore scripts now cover PostgreSQL and the private S3-compatible document bucket under the ignored root `backups/` directory. The database dump and each downloaded document object receive SHA-256 checksums; restore verifies both before prompting for confirmation or performing destructive operations. It also compares the exact local document file set with the checksum manifest, rejecting missing or unexpected files and supporting a genuinely empty document bucket. This detects local backup corruption but does not prove source-bucket completeness or backup consistency during concurrent writes. Daily scheduling, encrypted/off-site replication, retention cleanup, and a successful isolated restore drill remain release blockers.

## Authentication and authorization

- JWT identity, organization, role and enabled status are checked against the current database user.
- Performance review operations enforce organization Admin / platform Super Admin access at the service boundary. Holiday mutations and organization settings updates enforce the same admin roles, while their read operations remain available to authenticated organization members; regression tests assert these policies.
- Organization listing, lookup, creation, update and deletion require platform Super Admin at the service boundary. Role administration requires organization Admin or platform Super Admin. Global permission definitions are readable to authenticated users, while permission mutations require platform Super Admin; regression tests assert these method policies.
- Refresh-token/session lifecycle, server-side token revocation and MFA enrollment/recovery are present in the current branch.
- Invitation tokens are expiring, one-time and stored as hashes.
- Tenant business access is not granted to platform Super Admin by default; support access is a separate workflow.
- MFA and additional authentication hardening are considered sufficient for the current MVP scope. Do not expand this area without a concrete release-blocking defect.
- Tenant isolation now has database-enforced composite foreign keys for employee salary history, statutory payroll profiles and payroll adjustments (V41), plus shift assignments, attendance corrections and annual leave ledger entries (V42), and employee documents and invitation tokens (V43). These constraints bind employee and organization pairs, bind shift assignments to shifts in the same organization, bind corrections to the attendance owner's employee, bind leave ledger entries to the employee and leave request owner, and prevent a document or invitation from referencing an employee in another organization. PostgreSQL integration tests reject cross-organization and cross-employee relationships. The bounded tenant-isolation baseline is closed for the reviewed MVP paths: JWT identity is revalidated against the database; request tenant context is cleared at request start and end; employee, payroll, shift, attendance, leave, document and invitation ownership have scoped service/query checks or database relationship constraints; organization exports are scoped; and targeted cross-tenant regression tests cover the highest-risk relationships and payroll/document access. This is not a claim of exhaustive API fuzzing or complete backend-connected E2E coverage; those remain part of the broader integration-test roadmap and do not reopen this completed baseline without a reproducible defect. Organization-wide report summaries, payroll summary, branch reads, department reads and audit log reads have explicit administrator-only method guards. Subscription payment submission/history and organization subscription management are Admin-only, while platform payment review is Super Admin-only at the service boundary. Leave service methods now also enforce employee self-service, manager review, and administrator balance-adjustment roles. Payroll ID lookup has an explicit cross-organization isolation regression test. Payroll adjustment approval now scopes its target-period payroll lookup by both employee and active organization; service regression tests verify the organization predicate and reject adjustment IDs belonging to another organization. Document download and these read guards have regression coverage. Manager document access includes the manager's own employee profile and files, including restricted personal categories, while direct-report access remains category-limited; a regression test covers the manager's own restricted-document download.

## Payroll — current implementation and known gaps

- **MVP scope decision (2026-12-25):** Treat the existing 2026 payroll workflow and statutory engine as implemented for the current MVP; do not add further payroll features or reopen its architecture unless a reproducible defect is found. Keep 2027 payroll unavailable until the complete official year-specific tax, SGK and incentive parameters are published, seeded and validated. This does not represent SMMM/legal certification or approval for statutory filing.


- The statutory engine calculates gross earnings, paid-day proration, SGK base limits, employee SGK/unemployment premiums, cumulative wage income tax, minimum-wage income-tax exemption, stamp tax, employer premiums, configured incentives, net salary and employer total cost.
- Employee profiles support standard 4/a and social-security-support status, employer incentive selection, meal/transport payment methods, paid days, minimum-wage exemption selection and previous-employer cumulative tax base/withholding.
- Statutory snapshots retain the applied legal parameter ID and employee payroll profile inputs. V37 stores the actual monthly minimum-wage income-tax base and backfills existing snapshots so partial/zero-work months do not get treated as full months.
- V37 initially adjusted the 2026 employer SGK base incorrectly; V39 restores the correct 21.75% SGK-only rate because the 2% employer unemployment contribution is calculated separately. Configured 2-point/5-point incentives are applied once against the SGK-only base.
- The current statutory seed covers 2026 only. The 2027 gross minimum wage is officially 42,966.00 TL (daily 1,432.20 TL) from 2027-01-01, published by the Ministry of Labour and Social Security and the Official Gazette on 2026-12-25. A complete 2027 income-tax tariff and all other effective-dated payroll parameters are not yet available in the repository, so no partial 2027 legal parameter row is seeded. The payroll engine fails closed when no effective rule exists, rejects a rule whose tax year differs from the payroll period, and validates tax bracket year/order/continuity/rates/cumulative base tax before calculating. The April 2026 meal SGK rule is implemented in V38/V40 with eligible-workday snapshots and regression coverage. Add 2027 parameters only after the full applicable official rules are published and reviewed.
- The SGK meal-benefit exemption changed to 300 TL per eligible day effective 2026-04-17. V38 stores both effective rule periods; V40 snapshots benefit-eligible workday counts and uses completed attendance days to split April 2026 between the pre-change 158 TL/23.65% rule and the post-change 300 TL/100% meal-card rule. When no attendance records exist, April falls back to the earlier rule conservatively.
- Employer incentive eligibility is currently selected in the employee payroll profile; organization-level legal eligibility evidence/approval is not automated.
- No legal parameter administration/version approval screen exists. Legal rates are currently seeded through migrations.
- Special regimes such as R&D incentives, apprentices, disability deductions, complex part-time insurance, foreign-worker exceptions, severance/notice pay and electronic Muhtasar/SGK declaration filing are not claimed as supported.
- The payslip is an internal payroll statement, not a certified statutory declaration or accountant-approved filing.

## Employee relationship tenant integrity

- Flyway migrations run through V48. V45 creates employment-period history; V46 creates effective-dated assignment history; V47 snapshots subscription billing-period employee counts; V48 adds shift notification support. Composite PostgreSQL foreign keys enforce same-organization employee relationships to department, primary branch and optional direct manager. CI integration tests attempt and reject each cross-organization relationship.

## Tenant isolation baseline closure

- The bounded MVP tenant-isolation checklist is complete and consolidated on `main`: JWT/database identity validation, request-scoped tenant context cleanup, reviewed employee/payroll/attendance/leave/shift/document/report/export/service access boundaries, database ownership constraints through V46, and targeted cross-organization regression coverage. The merged implementation passed Backend and Frontend CI; the latest code-bearing backend run executed 315 tests with zero failures. Do not repeat the same audit without a new defect or changed feature. Remaining browser-to-backend E2E, live-provider and operational recovery work is tracked separately.

## Tenant context lifecycle

- The JWT authentication filter clears stale thread-local tenant context before processing each request and clears the current request context in a `finally` block. Regression tests verify unauthenticated requests cannot inherit a previous tenant and authenticated requests receive only the database-revalidated tenant during the request. This is request-thread hygiene; it does not replace organization-scoped repository queries, authorization checks or database tenant constraints.

## Documents and operations

- The Spring Boot S3 adapter uses AWS SDK v2 and path-style requests. CI exercises the adapter against LocalStack S3 for upload, download, delete and missing-object behavior. This verifies the S3-compatible application path, not Cloudflare R2 credentials or account policy. No live R2 integration, least-privilege token verification, production SMTP authentication/deliverability, malware scanning, retention policy, provider-native versioning, local-to-cloud migration or recovery drill has been completed.
- Email outbox now recovers a concurrent duplicate enqueue race through the database unique constraint and returns the existing message ID; a regression test covers the constraint-conflict path. Delivery is at-least-once: a crash after SMTP acceptance but before marking the row SENT can cause a retry and duplicate delivery. Exactly-once SMTP delivery is not guaranteed; provider-side monitoring and permanent-failure alerting remain operational tasks. SMTP delivery semantics, retry/backoff under real provider failures, stale-claim recovery and duplicate-delivery monitoring still need operational verification.
- Production secrets, SMTP credential rotation, CORS, monitoring, backup/restore and deployment runbooks require release review.
- Frontend CI runs Node-based regression tests for role-specific navigation, JWT role decoding, authentication-session persistence/cleanup and API error normalization, then builds, smoke-tests direct production-preview routes, runs Playwright Chromium browser checks for required/native email validation, protected-route redirection, mocked login/dashboard navigation, employee leave submission and manager leave approval, and lints. These API-mocked browser tests do not validate backend persistence or server-side authorization. Separate backend HTTP/PostgreSQL integration tests cover leave, shift/attendance, payroll, documents, subscription payment activation and employee create/invite/activate/offboard/rehire. Full browser-to-backend E2E and organization-registration/setup-to-first-dashboard coverage remain outstanding.
- Backend tests include JUnit/Mockito and PostgreSQL-backed Flyway/constraint tests. latest main CI passed 315 backend tests with zero failures, including `DocumentSubscriptionApiIntegrationTest` for document authorization and subscription payment activation, plus leave, shift/attendance, payroll, LocalStack S3 and Mailpit SMTP integration tests. Frontend CI also passed.

## Release blockers

The bounded MVP tenant-isolation baseline is **closed**; do not list it as an open generic P0. Remaining release work is separated by what can be completed in code/CI and what requires a real environment.

| Priority | Gap | Required exit |
|---|---|---|
| P1 | Core journeys lack complete backend-connected browser E2E coverage | Backend HTTP/PostgreSQL integration now covers leave, shift/attendance, payroll, documents and subscription activation. Add onboarding/invitation, offboarding/rehire, subscription cancellation/expiry, remaining monthly workforce workflows and browser-to-backend coverage |
| P1 | Representative migration upgrade is not verified | Clean install and upgrade from representative existing data pass through V48 |
| P1 | Live R2 account and recovery are not verified | Private R2 bucket, scoped token, anonymous-access denial, real upload/download/delete, wrong-bucket denial and isolated restore pass; LocalStack S3 CRUD compatibility is already covered in CI |
| P1 | Backup/restore and production operations are not verified | Daily encrypted/off-site backup, isolated restore drill, measured RPO <= 24h / RTO <= 8h, monitoring and runbooks |
| P1 | Real SMTP delivery is not verified | Invitation and workflow notifications pass through the selected provider; retries and permanent failures are observable |
| P1 | Production configuration and legal/privacy reviews are outstanding | CORS/TLS/secrets/logging verified; KVKK, working-time and supported payroll profile reviews recorded |
| P2 | Pricing catalog and automated payment provider remain open | Monthly/yearly plan prices and payment provider are explicitly configured before commercial billing |
| P2 | Malware scanning, retention lifecycle and object access logs are not fully operationalized | Approved controls and evidence before storing real employee documents at scale |

2026 statutory payroll is frozen at the agreed MVP scope. Do not add speculative payroll features. 2027 payroll remains fail-closed until all official parameters and professional review are complete.
 
## Branch and verification notes

- All implementation work is consolidated on `main`; PRs #1, #2 and #11 are merged. Do not create feature branches or PRs for routine development.
- Latest code-bearing verification commit: `16b2dd68bc19bca7c964c169f2f85dd299f46963` (2026-12-26), with 315 backend tests passing and Frontend CI passing. Documentation-only reconciliation commits followed and both Backend CI and Frontend CI passed on the refreshed documentation baseline. Docker Compose validation, backup/restore script syntax, LocalStack S3 and Mailpit SMTP integration also passed in CI. These checks do not prove browser-to-backend E2E, live R2/production SMTP, representative historical-data migration, production deployment or a real recovery drill.
- Do not describe WorkPulse as production-ready until all release blockers above are closed and the pilot/production gate in `ROADMAP.md` is met.


## Document storage consistency

- Document uploads now remove the newly stored object if database persistence fails, preventing orphaned files in local or S3-compatible storage.
- Organization CSV export neutralizes spreadsheet formula-leading text even when whitespace or a byte-order mark precedes the formula marker; a regression test covers a whitespace-prefixed formula-like organization name.
- A regression test verifies cleanup is attempted and audit logging is not started when persistence fails.

- S3-compatible storage now wraps both service-side S3 errors and SDK client/transport failures in the application's storage exception; missing objects retain a dedicated not-found message. Regression tests cover client transport failures on load and delete.
