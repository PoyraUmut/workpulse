# Current Repository State

**Snapshot:** GitHub `development/workpulse-mvp`, active development branch. The latest increments add async tenant-context preservation for owner-only organization exports and a tenant-scoped support ticket workflow with a Super Admin support queue. The export implementation, including final CSV numeric-safety and transaction refinements, passed backend build and 192 unit tests plus frontend CI on code commit `1240a793`. This is not a production release.

## Overall status
**Pre-MVP / active development.** Backend modules and React foundation exist, but end-to-end workflows, security hardening, operational readiness and several frontend modules remain incomplete. Do not describe this system as production-ready or feature-complete.

## Backend
- Java 21, Spring Boot 3.5.16, Maven; package-by-feature modular monolith.
- PostgreSQL 17, Spring Data JPA, Flyway; migration directory contains V1 through V23.
- Domains include organization, department, employee, attendance, leave, payroll, performance, shift templates, documents, notifications, roles/permissions, settings, holidays, audit, dashboard, reports, auth, onboarding, invitation, email and support.
- Swagger/OpenAPI configured at `/swagger-ui` and `/api-docs`.
- Backend tests are primarily JUnit 5/Mockito service unit tests; no full Testcontainers integration suite found.

## Authentication and onboarding
- `POST /api/v1/auth/login` verifies credentials and returns JWT.
- `POST /api/v1/auth/register` exists as separate registration flow.
- `POST /api/v1/onboarding` is public in current SecurityConfig. It creates Organization, default settings/roles, General department and ADMIN User, then returns JWT.
- Current onboarding does **not** create Employee profile.
- No refresh-token/session endpoint or MFA. Authenticated logout now revokes all current access tokens for the user through a persisted token-version check.
- Invitation flow has been extended with expiring, hashed one-time tokens, activation and renewal endpoints, and employee-facing activation UI. End-to-end SMTP delivery and invitation lifecycle verification remain outstanding.

## Frontend
- React 19/Vite 8, React Router 7, Redux Toolkit, TanStack Query, Axios, React Hook Form, Tailwind.
- Providers, guest/protected route wrappers, login/register pages, auth session module and Axios interceptors exist.
- Auth session uses browser `sessionStorage`; Axios attaches Bearer token, clears session/redirects on 401 and shows toast on 403.
- Dashboard displays active employees, present today, pending leave, absent today, recent activity and quick links.
- Employee, manager team, leave, branch, department and attendance feature pages exist. Shift planning now has a Turkish page for one-off and weekly recurring assignments, employee schedule views and manager team scoping. The payroll workflow has administrator management and employee/manager self-service views. The document workspace is now connected at `/documents`: employees upload/view/download their own documents, managers handle direct reports excluding Contract/Identity, and administrators manage organization-wide documents. The support workspace is connected at `/support` for tenant administrators and platform Super Admin. Full document E2E and operational storage validation remain outstanding.
- Frontend has dev/build/lint/preview scripts but no dedicated Vitest/RTL/Playwright setup.
- Frontend is not a Docker Compose service.

## Data and infrastructure
- V1 is a PostgreSQL dump-style baseline; V2 adds employee owner flag, nullable user-to-employee relation and invitation token storage.
- Hibernate validates schema; changes require new Flyway migrations.
- Docker Compose starts PostgreSQL and backend. Inspect actual env_file and profile before relying on setup instructions.
- File storage supports a local provider and an S3-compatible provider selected by `STORAGE_PROVIDER`. The S3 provider uses private bucket operations (no public ACL), AWS SDK credential-chain configuration, and validates UUID-based object keys. Docker Compose provisions MinIO and a private `workpulse-documents` bucket for local deployment. Backend/frontend CI passed for the S3 implementation; real MinIO integration, production secret management, lifecycle/versioning, backup/restore and local-to-S3 migration remain outstanding. Existing local storage remains available; upload requests are limited to 10 MB files / 12 MB requests.
- Development defaults and local CORS are present; never reuse development secrets/configuration in deployment.

## High-priority gaps
| Priority | Observation | Required direction |
|---|---|---|
| P0 | JWT filter now validates token signature/expiry and matches user ID, organization ID and role claims against the enabled database user. It builds Spring Security authorities from that same verified user record, avoiding a second user lookup after claim validation. | Add broader cross-tenant authorization tests for every module and server-side session revocation. |
| P0 | Tenant isolation depends on individual service/repository queries. | Enforce organization ownership and branch/department scope on every read/write/export. |
| P0 | Payroll and document access require complete authorization review. Document reads are restricted to Admin (organization-wide), Manager (direct reports) and Employee (own documents); Super Admin has no document access. Upload follows the same employee scope; deletion is Admin-only. Negative tests cover employee and manager cross-scope upload denial. Manager category visibility for CONTRACT and IDENTITY is enforced at query and detail/download/upload layers; content validation and full E2E coverage remain open. | Add private object storage, negative cross-tenant tests, and complete authorization review for audit/payroll/export. |
| P1 | HTTP Basic has been removed from the stateless JWT security chain. | Keep stateless authentication and session lifecycle under review. |
| P1 | CORS permits only local Vite origin. | Externalize and restrict per environment. |
| P1 | Invitation activation, token hashing/expiry and renewal endpoints are implemented. | Complete SMTP delivery and invitation lifecycle E2E; add explicit revoke flow if required. |
| P1 | Refresh-token/session lifecycle and MFA are not implemented. Logout increments a persisted token version and invalidates existing access tokens on the next request. | Add refresh/session lifecycle and MFA before production. |
| P1 | Attendance snapshots assigned shift times, calculates lateness and candidate overtime against net scheduled minutes, records actual breaks, supports overtime decisions and audited correction requests. | Add correction withdrawal/history refinements and stronger persistence integration tests. |
| P1 | Shift assignments support employee-specific date/time intervals, overnight shifts, weekly weekday recurrence (maximum 90 days), tenant scoping and overlap rejection. | Add effective-dated schedule history and migration upgrade tests. Future assignment edits deactivate the old row and create a replacement to preserve history; cancellation deactivates the future row. |
| P1 | Leave lacks policy-versioned balance ledger. | Policy snapshots, approval history and immutable ledger. |
| P1 | Payroll API access is restricted to organization administrators for management actions; employees and managers can view only their own payroll. Explicit HR salary permissions are not complete. | Add effective-dated compensation, monthly close and controlled adjustment. |
| P1 | Local file storage is path-hardened and upload-size limited; content signatures are checked against supported extensions and manager visibility restrictions for CONTRACT and IDENTITY are enforced. Private object storage and complete access auditing remain open. | Move to private storage, retain access audit, and complete document E2E validation. |
| P2 | Notifications now have a personal inbox, unread count, mark-read/delete actions, admin-only manual creation, and employee alerts for leave approval/rejection. Notification delivery is synchronous and not yet backed by an outbox. | Transactional outbox, idempotency, retries, and notifications for attendance correction decisions, shift changes, and other HR events. |
| P2 | Employee, leave, attendance, shift and payroll screens exist, but several employee-facing workflows and full E2E journeys remain incomplete. | Complete remaining vertical slices and remove any residual placeholder flows. |
| P2 | Frontend automated test tooling absent. | Add component and E2E tests. |

## Latest development work
- Manager leave approval/rejection is authorized at the controller and scoped in the service to direct reports.
- Payroll controller and service access are restricted to tenant `ADMIN`; platform `SUPER_ADMIN` has no default tenant business access. Dedicated salary permission design is still required.
- Attendance check-in/out uses authenticated employee ownership for `EMPLOYEE` and `MANAGER`, prevents multiple open sessions, supports overnight checkout, exposes identity-based `/api/v1/attendance/mine/check-in` and `/mine/check-out` endpoints, and limits manager history to direct reports. Check-in is rejected when the employee has an approved leave covering the current work date, preventing approved leave and active attendance from conflicting.
- Attendance snapshots matching shift start/end and planned break minutes at check-in; matching supports employees arriving up to four hours before a scheduled shift. Late minutes are calculated against the scheduled start.
- Employees can start/end breaks through `/api/v1/attendance/mine/break/start` and `/mine/break/end`. Actual break minutes are accumulated, checkout is blocked while a break is active, and net working minutes exclude recorded breaks.
- Candidate overtime is calculated as net recorded work minutes above scheduled net minutes (shift duration minus planned break). Candidate overtime starts in `PENDING`; tenant admins can decide organization-wide and managers can decide only for direct reports. Decisions are audit logged and stored with decision time/user. Payroll creation now snapshots the total approved overtime minutes for the employee and calendar month into the payroll record. The monetary overtime payment remains a separately supplied amount because no organization overtime rate/multiplier policy has been defined; the system does not invent one. Approvals made after payroll creation do not silently alter the payroll snapshot.
- Authorized administrators can recover any open attendance record in their organization; managers can recover only direct reports. The recovery endpoint requires a verified checkout timestamp in the past, after check-in and within 24 hours. If a break is still active, its actual end timestamp is mandatory and must fall between break start and checkout. Recovery closes the attendance, recalculates net working time and candidate overtime, and writes an audit event. The attendance table exposes this action to admins and managers.
- Employees and managers can submit attendance correction requests for their own completed records. Only one pending request per attendance is allowed; requested intervals must remain on the original work date, be no longer than 24 hours and end in the past. Admins can review organization-wide; managers are limited to direct reports. Approval updates the attendance record and recalculates net work, lateness and candidate overtime; rejection preserves the original record. All decisions are audited.
- Attendance UI is connected at `/attendance` for employee self-service, manager team visibility and administrator organization-wide visibility.
- Fixed eight-hour overtime inference has been removed. Schedule-aware overtime is now calculated where a shift assignment matches, but remains an unapproved candidate pending the approval workflow.
- Shift template read access is available to authenticated organization roles; create/update/deactivate operations are restricted to administrators and managers.
- Shift assignment API and UI support one-off and weekly recurring assignments, overnight intervals, employee self-service schedules, manager direct-report scoping, administrator organization-wide visibility and overlap rejection.
- Future shift assignments can be edited or cancelled by tenant admins and managers. Managers are restricted to direct reports; only assignments that have not started can be changed. Editing deactivates the old row and creates a replacement row, preserving the prior assignment record. Cancellation deactivates the row without deleting history. The shift planning UI exposes both actions for future assignments.
- Migration V6 creates tenant-scoped shift assignment storage and indexes. V7 adds scheduled attendance snapshots and lateness; V8 adds planned/actual break tracking; V9 adds overtime approval state and decision metadata; V10 adds tenant-scoped attendance correction requests with a partial unique index for one pending request per attendance; V11 installs a PostgreSQL GiST exclusion constraint preventing overlapping active assignments for the same employee and organization.
- V11 checks for pre-existing active overlaps before adding the constraint. It fails without modifying existing schedules if any are found. The application retains preflight overlap checks and translates database constraint violations from concurrent writes into a business conflict. The update flow flushes the old assignment's inactive state before inserting its replacement.
- Migration V11 installs PostgreSQL `btree_gist` and an exclusion constraint preventing overlapping active shift assignments for the same employee and organization. Existing overlapping active records cause the migration to stop with an explicit error rather than silently changing schedules. V12 adds a non-negative `approved_overtime_minutes` snapshot field to payroll records. Service-level overlap checks remain for user-friendly validation; database violations from concurrent inserts/updates are translated to a business conflict.
- A PostgreSQL-backed `@SpringBootTest` verifies that V11 installs the exclusion constraint and rejects an overlapping active assignment, and that V12 installs the payroll overtime snapshot column. The CI workflow provisions PostgreSQL 17 for these tests.
- Automated shift tests cover overnight assignments, weekly recurrence, overlap rejection, the 24-hour duration limit, future assignment replacement, overlap rejection during edits and cancellation. A PostgreSQL-backed Spring Boot integration test runs Flyway migrations and proves that the database rejects overlapping active assignments. Attendance tests cover late and early shift matching, scheduled metrics, net working time, break lifecycle, active-break checkout blocking, overtime decisions, manager direct-report authorization, correction submission, interval validation, correction approval, manager scope and open-attendance recovery validation/calculation.
- Payroll creation sums only completed attendance records with `overtimeApprovalStatus = APPROVED` and `workDate` within the payroll month. The sum query uses the JPA `Long` aggregate type and safely converts it to the persisted integer snapshot. The snapshot is returned by `PayrollResponse`; the manually entered `overtimePayment` continues to feed gross/net salary because no organization overtime rate/multiplier policy has been defined. Unit tests cover monthly boundaries and no-approved-overtime behavior; PostgreSQL integration coverage verifies that pending, rejected and out-of-period minutes are excluded. The administrator payroll page supports create, approve and mark-as-paid actions. Backend build and all 154 tests passed on `027f0ff`; frontend build and lint passed on `027f0ff`.


- JWT authentication verifies the signed, unexpired token and compares its user ID, organization ID and role claims to the current enabled database user. `CustomUserDetailsService` can now build authorities from that already-loaded user, so the filter does not re-query by email between claim validation and authority construction. Regression coverage verifies authentication uses the verified database user; backend and frontend CI passed on commit `57dd2d89`.

- Document storage rejects empty files, generates UUID-based stored names with sanitized extensions, validates stored names before every load/delete, resolves paths beneath the normalized storage root, rejects symbolic-link targets, and limits multipart uploads to 10 MB per file / 12 MB per request. Document APIs now scope Admin to the organization, Manager to direct reports, and Employee to their own documents; Super Admin is denied document access and only Admin can delete. Regression tests cover path traversal, empty uploads, employee cross-scope upload denial and manager non-report upload denial. Backend build and all 162 tests passed on code commit `64fa4be`; frontend build and lint also passed.

## Existing test inventory
Service tests exist for attendance, audit, auth, dashboard, department, document storage, email, employee, holiday, notification, organization, organization settings, permission, reports, roles and shift assignments. One PostgreSQL-backed integration test verifies Flyway startup and the shift overlap constraint. Presence does not establish full coverage or security correctness.

## Do not infer
Backend CRUD is not a complete user feature. JWT claims do not prove tenant isolation. Permission tables do not prove enforcement. Migration/entity pairs do not prove production migration. Dashboard metrics do not prove absence calculations. Historical changelog completion markers are not acceptance evidence.

### Document category privacy (2026-12-24)
- Document category access is now enforced independently from employee reporting scope. Tenant Admin can access all categories; Employees can access their own documents; Managers can access documents for direct reports except `CONTRACT` and `IDENTITY`.
- Manager document lists exclude restricted categories at repository-query level, rather than filtering after pagination. The employee-specific manager endpoint retains its selected employee filter.
- Manager uploads of restricted categories and manager detail/download access to restricted documents are denied. Employee self-service access to their own identity and contract documents remains available.
- Added regression tests for restricted-category upload and detail access. Backend build and all 164 tests passed; frontend build and lint passed on code commit `66d046b`.


### Document upload content validation (2026-12-24)
- Uploads now accept only files whose detected content signature matches their filename extension: PDF, PNG, JPEG, DOCX, XLSX and PPTX. Unsupported formats, empty files and extension/content mismatches are rejected before the file is stored.
- The persisted document MIME type is derived from detected content, not the client-provided multipart Content-Type header.
- The existing 10 MB per-file / 12 MB per-request multipart limits remain in force.
- Added regression tests for invalid signatures, extension/content mismatches and I/O failures.
- Backend build and all 166 tests passed; frontend build and lint passed on code commit `c48b3e0`.
- Private object storage, full document E2E, malware scanning and retention/deletion lifecycle remain outstanding. Signature checks are file-type validation, not antivirus or a guarantee that a file is safe to open.


### S3-compatible document storage (2026-12-24)
- Added AWS SDK v2 S3 integration behind the existing `FileStorageService` abstraction. `STORAGE_PROVIDER=s3` selects S3; `local` remains the default.
- S3 object operations use private bucket access without public ACLs. The standard AWS credential provider chain is used, so production deployments can provide IAM roles or standard AWS credential environment variables.
- Added MinIO and a bucket initialization service to Docker Compose. The bucket is created with anonymous access disabled.
- S3 downloads return a resource carrying the stored filename; UUID key validation is applied before load/delete.
- Added mocked S3 service tests for upload, content mismatch rejection, download, path traversal rejection and deletion.
- Backend CI is pending on this snapshot. The first run exposed an incorrect S3 builder type declaration; it was corrected in commit `1d09273`. Do not treat S3 integration as verified until the current backend CI completes.
- Production rollout still requires secret management, bucket lifecycle/versioning policy, backup/restore testing and a real S3/MinIO integration test. Existing database records created with local storage are not automatically migrated to S3.


### Leave working-day calculation (2026-12-24)
- Leave requests now store chargeable weekdays rather than calendar days. Saturdays, Sundays and organization holidays are excluded.
- Recurring organization holidays are applied by month/day across years, including safe handling for February 29 in non-leap years.
- The same calculation is used for employee self-service and administrator-created requests because both use the same service path.
- Requests covering no chargeable working days are rejected.
- The existing approval and overlap workflows remain unchanged. A versioned leave policy, balance ledger, entitlement checks, cancellation and approval history are still required before the leave module can be considered complete.
- CI for this latest change is pending; the S3-compatible storage work passed CI on commit `a7861ac`.


### Leave self-service cancellation (2026-12-24)
- Employees can cancel their own pending or approved leave request before its start date through `PUT /api/v1/leaves/{id}/cancel`.
- Cancellation is tenant-scoped, employee-ownership checked and audited with a dedicated `CANCEL` action. Started, rejected or already cancelled requests cannot be cancelled through this endpoint.
- Migration V13 extends the leave status and audit action database constraints.
- The employee leave page exposes cancellation for future requests and refreshes leave/dashboard data after success.
- Backend and frontend CI passed on the prior working-day calculation commit `b27a313`; CI for cancellation and V13 is running.


### Annual leave balance ledger (2026-12-24)
- Added immutable-style ledger entries for annual allocation, carry-over, usage, reversal and manual adjustment.
- V14 creates the ledger table and backfills current-year annual entitlements from organization settings plus approved current-year annual leave usage.
- The employee endpoint `GET /api/v1/leaves/me/balance` returns entitlement, carry-over, adjustments, used days and remaining days.
- Annual leave approval checks available balance and records a negative usage entry. Cancelling an approved future annual leave records a positive reversal. Other leave types do not consume annual leave balance.
- Organization annual entitlement and carry-over settings drive the yearly allocation. Unused previous-year balance is capped by the configured carry-over limit when the next year's allocation is initialized.
- MVP limitation: annual leave requests spanning calendar years are rejected; the current allocation uses the configured annual allowance as a calendar-year entitlement and does not yet implement statutory tenure-based Turkish Labor Law accrual. Historical backfill is limited to the current year. These policy/legal rules need explicit product/legal review before production.
- Backend/frontend CI for the ledger implementation is pending.


### Annual leave balance adjustments (2026-12-24)
- Organization ADMIN can add or subtract days from an employee's current-year annual leave balance through `POST /api/v1/leaves/employees/{employeeId}/balance-adjustments`.
- Adjustment requests require a non-zero day delta and a reason. The service blocks reductions that would make the remaining balance negative.
- Adjustments are stored as separate ledger entries and produce an audit log event; existing ledger entries are not edited.
- Backend CI (build + unit tests) and frontend CI passed for the core ledger and employee balance UI at commit `c2d9357`. CI for the admin adjustment endpoint is pending.


### Payroll period lifecycle (2026-12-24)
- Added organization-scoped payroll period records with OPEN/CLOSED state, close timestamp and closing user reference.
- V15 creates the payroll period table and backfills existing payroll months as OPEN.
- Payroll dates are normalized to the first day of their month; duplicate checks now operate on the normalized monthly period.
- Payroll creation atomically ensures and locks its period row, preventing a concurrent close from racing with a new payroll creation.
- Added period status endpoint `GET /api/v1/payrolls/periods/{year}/{month}` and close endpoint `POST /api/v1/payrolls/periods/{year}/{month}/close`.
- A period can close only when at least one payroll exists and every payroll in that month is marked PAID. A closed period rejects new payroll creation.
- Admin payroll UI shows period status and paid/total counts, and enables close only when all payrolls are paid.
- Backend/frontend CI for the period lifecycle is pending. Payroll calculation remains a simplified gross-minus-deduction model and is not statutory Turkish payroll/tax calculation.


### Payroll period CI follow-up (2026-12-24)
- The first backend CI after adding payroll periods compiled successfully but two existing PayrollServiceImplTest cases failed because their Mockito fixture did not include the new PayrollPeriodRepository dependency.
- Updated the test fixture to mock atomic period initialization and return an OPEN period. This is a test setup correction; payroll runtime code was not changed for this failure.
- Frontend CI passed on commit `84efaf6`. Backend CI for the fixture correction is running; do not mark the payroll period feature fully verified until it succeeds.


### Payroll calculation safeguards (2026-12-24)
- Payroll monetary inputs are normalized to two decimal places using HALF_UP rounding before totals are calculated.
- Gross salary is calculated from base salary + overtime payment + bonus; net salary is gross salary - deduction.
- Payroll creation rejects deductions greater than gross salary, preventing negative net pay.
- API request validation limits each monetary input to 10 integer digits and 2 fractional digits, matching the database precision.
- Added focused service tests for excessive deductions and monetary rounding. Existing monthly duplicate test fixture now uses the normalized first day of the month.
- CI for the latest commit `94c6071` is pending. Payroll remains a configurable gross/net calculation, not statutory Turkish payroll, tax, SGK or withholding calculation.


### Payroll calculation preview and validation completion (2026-12-24)
- All four monetary inputs (base salary, overtime payment, bonus, deduction) now enforce database-compatible precision: up to 10 integer digits and 2 fractional digits.
- Admin payroll creation form displays a live gross / deductions / estimated net preview.
- The form blocks submission when a value is invalid, has more than two decimal places, or deductions exceed gross earnings; backend remains authoritative.
- Focused payroll test fixture was corrected so the deduction-rejection path does not fail on unrelated Mockito stubs.
- Latest backend/frontend CI status must be checked on the branch before treating this increment as verified.


### Payroll component breakdown (2026-12-24)
- Payroll API responses now include categorized component snapshots derived from the persisted payroll amounts: base salary, overtime, bonus and deduction.
- Each component exposes a stable code, Turkish display label, earning/deduction type and amount. The employee payroll view renders these components as an itemized statement and separately shows approved overtime minutes, gross earnings and payment date.
- Existing payroll columns remain the source of truth; the breakdown does not duplicate monetary state or introduce a second editable ledger.
- Added focused service assertions for component count, stable codes and earning/deduction classification.
- CI for this increment is running. This itemization is a presentation/API foundation; it does not yet calculate Turkish income tax, SGK premiums, stamp tax, exemptions or statutory overtime rates.


### Payroll allowances and component CI correction (2026-12-24)
- Added V16 migration for persisted meal and transport allowances with non-null zero defaults, preserving existing payroll records.
- Payroll creation accepts validated meal and transport amounts; gross and net totals include both allowances.
- Payroll component responses and employee itemized statements include separate meal and transport entries.
- Admin payroll form includes both amounts in its live calculation preview and request validation.
- Backend CI for the earlier component response commit exposed a missing `java.util.List` import in the mapper. The import was restored; this correction is included before validating the allowance increment.
- Added focused service coverage for allowance totals and component classifications. Allowance treatment is currently gross configurable earnings; no Turkish tax/SGK exemption is inferred or applied.
- CI for the allowance increment is pending.

- Payroll workflow now supports tenant-scoped employee payroll creation, approved-overtime minute snapshots, manual gross earnings/deductions (base salary, overtime payment, bonus, meal allowance, transport allowance), normalized monetary calculations, itemized API components, employee self-service payslips, administrator approval/payment transitions, and period closure only after all records are paid. V15 provides organization-scoped monthly period lifecycle; V16 adds meal and transport allowance columns. These are configurable gross-pay components, not a statutory Turkish net-pay engine: income tax brackets, SGK/unemployment premiums, stamp tax, minimum-wage exemptions, and legally determined allowance treatment are not calculated. Do not present the resulting net amount as a legally certified payroll.


### Documents vertical slice (2026-12-25)
- Connected the React document workspace at `/documents` to the existing document API.
- Employees can upload and view/download their own documents. For employee uploads, the backend derives the target employee from the authenticated user; a client-supplied different employee ID is rejected.
- Administrators can upload for active employees, list and download organization documents, and delete documents.
- Managers can upload for direct reports and list/download their documents. Contract and Identity categories remain restricted at the backend and are omitted from the manager upload choices.
- UI includes loading, empty, error, upload validation, download and administrator deletion flows.
- The existing API enforces organization scope, document category rules, file signature/extension validation and a 10 MB per-file limit. The UI is not an authorization boundary.
- Added a backend regression test proving employee upload uses the authenticated employee when no employee ID is sent. Backend build/unit tests and frontend CI passed on branch head `d27cdcc9`.
- Remaining: browser-level end-to-end coverage, malware scanning, access-log review, retention/deletion lifecycle, real private-storage integration and production object-store operations.


### Notification inbox and leave decision alerts (2026-12-25)
- Added a Turkish notification inbox at `/notifications` with all/unread filters, read-state styling, mark-as-read and delete actions.
- The authenticated app header displays the unread count and refreshes it periodically. Notification list and count queries refresh every 60 seconds.
- Notification creation API is restricted to organization ADMIN; read/list/count/delete operations remain scoped to the authenticated user.
- Leave approval and rejection now create a LEAVE notification for the employee's account when one exists. Employee account lookup is constrained by organization.
- Added a service regression assertion for the approval notification. Backend build/unit tests and frontend CI must pass on the latest branch head before this increment is marked verified.
- Remaining: transactional outbox, retry/idempotency, notification preferences, email/push delivery, and alerts for additional HR events.


### Payroll lifecycle notifications (2026-12-25)
- Employees now receive an in-app PAYROLL notification when an administrator approves their payroll and when it is marked as paid.
- Employee account lookup is constrained by both employee ID and organization ID.
- Added service tests for payroll approval and payment notification dispatch. Backend build/unit tests and frontend CI passed on branch head `23d55de9`.
- Notification dispatch is currently synchronous in the same business transaction. A transactional outbox, retry/idempotency and notification delivery preferences remain future hardening work.


### Subscription trial lifecycle (2026-12-25)
- Added V17 subscription records with one subscription per organization. New workspaces receive a 30-day TRIALING subscription during onboarding; existing organizations receive a 30-day migration trial.
- Added organization-admin endpoints: `GET /api/v1/subscriptions/me` and `POST /api/v1/subscriptions/cancellation`.
- Added an admin subscription page showing status, trial end date, remaining days and period-end cancellation.
- Added server-side access restriction after trial expiry. Expired/cancelled tenants can still access subscription endpoints; normal application APIs return HTTP 402 and tenant data is retained.
- Added service tests for trial creation, expiry and cancellation scheduling.
- Pricing tiers, billing amounts, manual transfer/payment review and paid subscription activation are intentionally not fabricated because product pricing is still an open decision.
- Current limitations: one-trial-per-business cannot be enforced reliably until a business identity/tax identifier is collected. Pricing catalog/limits, bank account instructions, payment proof upload and automated data-retention policies remain unimplemented. Backend build and unit tests plus frontend CI passed on code commit `1240a793` (192 tests).


### Manual subscription payments and paid lifecycle (2026-12-25)
- V18 creates tenant-scoped subscription payment records, review metadata, status constraints and a partial unique index allowing one pending payment per organization.
- Organization admins can submit monthly/yearly payment notices with a paid plan code, reported amount, transfer reference and optional note. They can view their organization's payment history only.
- Platform Super Admin can view pending payments across organizations and approve/reject them through a separate review screen/API. The review lookup uses a pessimistic write lock to prevent concurrent duplicate decisions.
- A payment is approved and the subscription activated in the same transaction. Activation requires the bank-verified amount to exactly match the submitted amount. The reviewer ID and timestamp are retained.
- Early renewals begin after the existing paid period, preserving unused time. Expired subscriptions begin a new paid period at approval time.
- Paid subscriptions enter PAST_DUE at period end, keep application access during a 7-day grace period, then become EXPIRED. Period-end cancellation becomes CANCELLED and access is restricted.
- Trial cancellation is finalized as CANCELLED at the trial end. The backend handles late first access after the grace period without granting an extra grace window.
- Backend tests cover payment submission, duplicate pending requests, approval/rejection, amount mismatch, early renewal, trial cancellation, paid expiry and grace-period transitions.
- Frontend CI passed on branch head `71370875`. Backend build/unit tests (190 tests) and frontend CI passed on code commit `71370875`.
- Pricing catalog/limits, bank account instructions, payment proof upload and export-only expired access remain unimplemented. No package prices or bank details are fabricated.


### Organization data export and expired-subscription access (2026-12-25)
- V19 adds a dedicated `users.is_organization_owner` marker. New workspace creators are marked explicitly; existing organizations are backfilled to their earliest ADMIN account so owner identity does not depend on an employee profile being present.
- `GET /api/v1/exports/organization` streams a ZIP archive and remains reachable after trial or paid subscription expiry. The endpoint requires ADMIN role and the persisted organization-owner marker; other administrators and employees cannot export.
- Export includes organization, branches, departments, user accounts (never passwords), employees and compensation fields, leave requests, annual leave balance ledger, attendance, attendance correction requests, all shift assignments including inactive history, payroll, payroll periods, document metadata and original uploaded document files.
- Tabular datasets are UTF-8 CSV with headers, stable paginated ordering and spreadsheet-formula protection for text values. Negative numeric values remain numeric. Original documents are stored under a documents folder inside the ZIP.
- The export is streamed in pages rather than assembled as one in-memory archive. Export generation is recorded in the audit log.
- The subscription access filter permits only the exact organization export endpoint in addition to subscription management APIs after expiry; all other normal tenant APIs remain blocked with HTTP 402.
- The subscription page displays a ZIP download action for EXPIRED/CANCELLED status. Backend build and 192 unit tests plus frontend CI passed on `1240a793`.


### Support tickets vertical slice (2026-12-25)
- V20 creates organization-scoped support tickets and conversation messages with database constraints for category, priority, status and sender role.
- Organization ADMIN can create tickets, list and read only tickets belonging to the authenticated organization, inspect message history and reply. Employees and managers must contact their organization administrator.
- Platform SUPER_ADMIN has a separate support queue that can list tickets across organizations, inspect conversations, reply and update ticket status. This is a narrow support workflow; it does not grant default access to tenant HR data.
- Ticket states are OPEN, IN_PROGRESS, WAITING_FOR_CUSTOMER, RESOLVED and CLOSED. Resolved/closed tickets cannot receive new messages; closed tickets cannot be changed.
- The /support React page supports ticket creation, category/priority selection, conversation history, replies and platform status management.
- Backend regression tests cover ticket creation, cross-organization read denial, closed-ticket reply denial and denial of platform queue access to organization admins. Backend CI passed on 09bd081; frontend build/lint passed on 49f93fc.
- Remaining: notification delivery for support replies, attachment uploads, response-time/SLA reporting and frontend browser-level E2E coverage.


### Server-side access-token revocation (2026-12-25)
- V21 adds a non-null `users.token_version` column with a default of zero, preserving existing users and existing JWTs.
- New access tokens include the current token version. The JWT filter compares it with the persisted user value on every authenticated request; tokens with an older version are rejected.
- Authenticated `POST /api/v1/auth/logout` increments the user's token version and records an AUTH/LOGOUT audit event. This revokes all currently issued access tokens for that user, not just the browser's current token.
- The frontend calls the logout endpoint before clearing its local session and always clears the local session even if the network request fails.
- Added regression tests for logout version increment/audit and rejection of a revoked token. Backend CI and frontend build/lint passed on commit `e1bb58a`.
- Refresh-token rotation is implemented with SHA-256 token hashes, seven-day expiry, HttpOnly cookies and logout-wide revocation. Per-device session management, MFA and password-change-driven token revocation remain open.


### Transactional email outbox foundation (2026-12-25)
- V22 creates a persistent email outbox with unique idempotency keys, PENDING/PROCESSING/SENT/FAILED states, attempt tracking and scheduled retry timestamps.
- Invitation creation now stores its email in the outbox in the same transaction as the invitation token. A failed SMTP attempt no longer gets silently swallowed after the invitation has been created.
- A scheduled dispatcher claims batches under database row locks, sends synchronously so delivery exceptions are observable, retries failures with exponential backoff (up to five attempts), and releases stale PROCESSING claims after ten minutes.
- Email delivery is at-least-once: a process crash after SMTP accepts a message but before SENT is committed can cause a retry. Provider-level idempotency is not available in the current SMTP integration.
- Backend/frontend CI for this increment must pass before treating it as verified. Email provider configuration and end-to-end SMTP delivery still require environment-level validation.


### Refresh-token lifecycle and retention (2026-12-25)
- V23 creates the refresh-token table with user ownership, unique SHA-256 hashes, expiry and revocation timestamps.
- Login returns a 15-minute access JWT and sets the seven-day refresh credential only in an HttpOnly cookie. The browser stores only the access token in sessionStorage.
- Refresh rotates the token under a pessimistic database lock. Invalid and expired credentials are rejected; expired credentials are marked revoked without rolling back the revocation.
- Logout revokes all refresh credentials for the user and increments the access-token version.
- A daily scheduled cleanup removes expired credentials and revoked credentials older than 30 days.
- Production defaults enable Secure cookies and require APP_CORS_ALLOWED_ORIGINS; configure the exact trusted frontend origins before deployment. SameSite=None is configurable for cross-site frontend/API deployments.
- MFA, per-device sessions, CSRF/Origin hardening for cookie-authenticated refresh requests and deployment-level cookie/CORS verification remain open.
