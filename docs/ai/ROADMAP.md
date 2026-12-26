# Delivery Roadmap

Build backend and frontend in vertical slices. The phases below describe historical product scope; they are not permission to reopen completed phases. The only remaining execution scope is [GO_LIVE_REMAINING_25.md](GO_LIVE_REMAINING_25.md).

## Phase 0 — Baseline
Reconcile registration/onboarding; clean build and clean-DB Flyway validation; record controller/DTO contracts; decide environment/secrets; create tenant/security test matrix.
**Exit:** reproducible builds, clean migration, documented API, no compile blocker.

## Phase 1 — Security (P0)
Reconcile JWT claims with enabled DB user; enforce tenant ownership and direct-report-only Manager scope; disable unnecessary HTTP Basic; externalize CORS; explicit permissions including salary/audit; hash invitation tokens and complete activation/resend/revoke; maintain refresh/session lifecycle and MVP MFA; secure audit and file downloads.
**Exit:** P0 tenant/authorization tests pass. Current MFA/authentication scope is sufficient; do not expand it without a concrete release-blocking defect.

## Phase 2 — Organization and employee
Branches/departments; employee, employment period and effective assignment; User/Employee separation; invitation; archive/termination/rehire; resumable setup wizard and import.
**Exit:** create -> invite -> activate -> transfer -> terminate/rehire E2E.

## Phase 3 — Leave
Types/policies, balance ledger, request/approve/reject/cancel, approval history, calendar and schedule-aware calculation.
**Exit:** all balance/overlap scenarios pass.

## Phase 4 — Scheduling
Work modes, effective schedules, templates, recurring assignments, weekly/monthly calendars, bulk publish, conflict/leave/scope checks.
**Exit:** office and shift organizations both work.

## Phase 5 — Attendance
Session/events, clock/break, overnight/incomplete checkout, corrections, schedule-based overtime and approval.
**Exit:** self-service and manager correction E2E.

## Phase 6 — Compensation and statutory payroll
Effective compensation history, monthly summary, approved additions/deductions, Turkish 4/a statutory gross-to-net calculation, cumulative income tax, minimum-wage exemptions, SGK/unemployment premiums, stamp tax, employer incentives/cost, previous-employer tax carryover, monthly close and employee payslip.
**Exit:** official-source legal fixtures pass for every supported profile and effective date; year-specific rules are versioned; historical snapshots remain stable; closed periods cannot be silently recalculated. Unsupported regimes are explicitly rejected rather than guessed.

## Phase 7 — Documents and notifications
Private object storage, categories/visibility/version/access logs, notification center, transactional outbox, retries/idempotency.
**Exit:** authorized document and event notification workflows.

## Phase 8 — Frontend and reports
Role/scope dashboards; employee, leave, shift, attendance, compensation screens; filters/exports/responsive accessibility; frontend component and E2E tests.
**Exit:** no core workflow depends on placeholder screen or direct API call.

## Phase 9 — SaaS and support
Plans/trial/employee-count snapshot; manual payment and receipt review; grace/cancellation; support tickets; Super Admin panel with controlled support access.
**Exit:** trial-to-paid, past-due, cancellation and restore verified.

## Phase 10 — Pilot/production
Security review, tenant tests, clean migration/recovery plan, backup restore (RPO 24h/RTO 8h), monitoring/runbooks, legal review for KVKK/leave/overtime/payroll/retention, pilot with office and shift customers.
**Release gate:** no P0; P1 journeys pass; tests pass; tenant isolation verified; statutory payroll fixtures pass; restore drill succeeds; no core placeholder.

## Verified delivery status — 2026-12-26

The execution checklist in [FINALIZATION.md](FINALIZATION.md) is authoritative for remaining work and release acceptance. All implementation is consolidated on `main`; the latest code-bearing verification commit is `9a4607c` (317 backend tests, zero failures; representative PostgreSQL V40→V49 upgrade test passed; backend-connected registration/MFA/dashboard Playwright E2E passed; Frontend CI passed). Flyway migrations are V1–V49. This roadmap remains the scope map.

- **Phase 0 — Baseline:** core builds, clean-database migration validation and API documentation exist. A V40→V49 PostgreSQL upgrade test now verifies legacy organization/branch/department, active/inactive employees, linked user and employment/assignment history backfills; expanding the fixture to legacy shift, attendance, leave, payroll and document rows remains outstanding.
- **Phase 1 — Security: CLOSED for the bounded MVP baseline.** JWT/database identity reconciliation, request-scoped tenant context, reviewed service authorization, scoped data access, V41–V46 ownership constraints and targeted cross-tenant regression tests are in place. Do not repeat the same audit without a reproducible defect or changed access path.
- **Phase 2 — Organization and employee: API WORKSPACE/EMPLOYEE ONBOARDING VERIFIED; BROWSER E2E PARTIAL.** A PostgreSQL-backed HTTP integration test verifies workspace registration, owner full-name persistence, trial subscription, `Merkez` branch, `Genel` department, Turkish settings, employee creation, invitation and activation. A separate lifecycle test verifies offboarding/account disablement, session invalidation, rehire, fresh invitation/reactivation and two persisted employment periods. Effective-dated branch/department/manager assignment history is recorded from V46 onward; pre-V46 transitions cannot be reconstructed. A backend-connected Playwright test now verifies registration, MFA setup/login and the first authenticated dashboard API response; broader browser business journeys remain outstanding.
- **Phase 3 — Leave: IMPLEMENTED CORE.** Request, approval/rejection, cancellation, balance ledger, holiday/workday calculation and PostgreSQL-backed authenticated HTTP leave workflow exist. Broader backend-connected browser E2E remains outstanding.
- **Phase 4 — Scheduling: IMPLEMENTED CORE / API VERTICAL SLICE VERIFIED.** Templates, recurring and bulk assignments, overnight shifts, overlap/leave checks, manager direct-report scope and history-preserving future edits exist. A PostgreSQL-backed HTTP integration test verifies a weekly recurring five-occurrence schedule, employee schedule retrieval and schedule-linked attendance check-in/out. Full monthly publish/planning and standard-hours office scenarios still need pilot-level verification.
- **Phase 5 — Attendance: IMPLEMENTED CORE / API VERTICAL SLICE VERIFIED.** Self check-in/out, breaks, overnight records, correction/recovery, shift-aware calculations and overtime approval exist. A live HTTP/PostgreSQL integration test verifies shift assignment and employee check-in/out persistence. The payroll integration now additionally verifies employee correction submission, Admin approval, corrected attendance/overtime persistence and separate overtime approval before payroll snapshot. Broader browser-to-backend E2E remains.
- **Phase 6 — 2026 payroll: FROZEN MVP SCOPE / API VERTICAL SLICE VERIFIED.** Existing supported-profile statutory engine, snapshots, approval/payment and period lifecycle remain in scope. A PostgreSQL-backed HTTP integration test verifies correction -> overtime recalculation -> overtime approval -> payroll snapshot, statutory persistence, payroll approval/payment, monthly period close and employee own-payslip access. Fix only reproducible defects. Keep 2027 calculation unavailable until complete official parameters and qualified review.
- **Phase 7 — Documents, notifications and subscription: API VERTICAL SLICES VERIFIED / OPERATIONS PARTIAL.** PostgreSQL-backed HTTP integration tests verify document upload/download/authorization/deletion and subscription payment submission/review/activation, cancellation scheduling, period-end cancellation, trial expiry and blocked workspace access. LocalStack S3 and Mailpit SMTP compatibility tests pass in CI. Live R2 credentials/bucket policy, real SMTP, retention/malware controls and recovery evidence remain outstanding. A configurable price catalog remains open.
- **Phase 8 — Frontend and reports: IMPLEMENTED CORE / E2E GAP.** Main role-based workspaces exist. Mocked browser tests do not establish persistence or backend authorization; add backend-connected critical journeys.
- **Phase 9 — SaaS and support: IMPLEMENTED CORE / COMMERCIAL CONFIGURATION GAP.** Trial, manual payment review, grace/cancellation, export and support-ticket foundations exist. Price catalog and automated payment provider remain open decisions.
- **Phase 10 — Pilot/production: NOT COMPLETE.** Live provider checks, representative migration upgrade, encrypted/off-site backup scheduling, isolated restore drill, production configuration, legal/privacy review and office/shift pilot sign-off remain release gates.

The former 75% estimate is retired. The remaining work is now explicitly weighted as exactly 25 percentage points in [GO_LIVE_REMAINING_25.md](GO_LIVE_REMAINING_25.md). Do not add work outside that list except a reproducible P0/P1 defect or explicit user-approved scope change. All seven critical journeys have at least one backend HTTP/PostgreSQL vertical slice; the correction/overtime-to-payroll handoff and one registration-to-authenticated-dashboard browser journey are now verified. This does not mean the product is fully end-to-end: most browser business scenarios still use mocked APIs, complete monthly office/shift workforce lifecycles remain to be verified, and migration-upgrade/live operational gates remain open. Documentation edits, isolated regression tests and a green CI run alone do not increase the overall product percentage.

## Priority
P0: data leak/loss, unauthorized access, tenant boundary, destructive integrity or statutory miscalculation; blocks release. P1: core workflow broken or not end-to-end verified; fix before pilot. P2: secondary issue with workaround. P3: polish.
