# Delivery Roadmap

Build backend and frontend in vertical slices. This sequence is a plan, not a completion claim.

## Phase 0 — Baseline
Reconcile registration/onboarding; clean build and clean-DB Flyway validation; record controller/DTO contracts; decide environment/secrets; create tenant/security test matrix.
**Exit:** reproducible builds, clean migration, documented API, no compile blocker.

## Phase 1 — Security (P0)
Reconcile JWT claims with enabled DB user; enforce tenant and branch/department scopes; disable unnecessary HTTP Basic; externalize CORS; explicit permissions including salary/audit; hash invitation tokens and complete activation/resend/revoke; maintain refresh/session lifecycle and MFA for Owner/Admin/HR; secure audit and file downloads.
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

## Verified delivery status — 2026-12-25

The roadmap below is a scope map; implementation status is summarized here to prevent completed work from being reopened as an active phase.

- **Phase 0 — Baseline:** core build, clean-database migration validation and API documentation are present. Representative historical-data upgrade coverage remains incomplete.
- **Phase 1 — Security (P0): CLOSED for the bounded MVP baseline.** JWT identity/database reconciliation, request-scoped tenant context, service authorization reviews, tenant-scoped data access, V41–V44 database relationship constraints and targeted cross-tenant regression tests are in place. Latest backend and frontend CI passed on commit `dd26b32405c768d13ba78e8d96c0cf899227e87f`. Do not repeat this audit without a reproducible defect or a changed access path.
- **Phases 2–9 — Product workflows:** the principal modules are implemented, including organization/employee, leave, scheduling, attendance, 2026 payroll, documents/notifications, reporting, subscriptions and support. The current work is verification and closing remaining workflow gaps, not rebuilding these modules.
- **Phase 10 — Pilot/production: NOT COMPLETE.** Live Cloudflare R2 upload/download and scoped-token verification, real SMTP delivery, backup scheduling/replication/retention, isolated restore drill, production configuration, legal review and office/shift pilot validation remain release gates.
- **Cross-cutting test gap:** current browser E2E uses mocked APIs. Backend-connected end-to-end journeys and representative historical migration-upgrade fixtures remain to be built. These are separate from the closed tenant-isolation baseline.

The overall MVP estimate remains approximately 75% complete until one of these remaining scope-level milestones is verified; documentation changes or isolated regression tests alone do not increase the percentage.

## Priority
P0: data leak/loss, unauthorized access, tenant boundary, destructive integrity or statutory miscalculation; blocks release. P1: core workflow broken; fix before MVP. P2: secondary issue with workaround. P3: polish.
