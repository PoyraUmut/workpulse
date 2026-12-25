# Delivery Roadmap

Build backend and frontend in vertical slices. This sequence is a plan, not a completion claim.

## Phase 0 — Baseline
Reconcile registration/onboarding; clean build and clean-DB Flyway validation; record controller/DTO contracts; decide environment/secrets; create tenant/security test matrix.
**Exit:** reproducible builds, clean migration, documented API, no compile blocker.

## Phase 1 — Security (P0)
Reconcile JWT claims with enabled DB user; enforce tenant and branch/department scopes; disable unnecessary HTTP Basic; externalize CORS; explicit permissions including salary/audit; hash invitation tokens and complete activation/resend/revoke; add refresh/session lifecycle and MFA for Owner/Admin/HR; secure audit and file downloads.
**Exit:** P0 tenant/authorization tests pass.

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

## Phase 6 — Compensation and close
Effective compensation history, monthly summary, approved additions/deductions, branch close/snapshots/lock/correction, employee own summary.
**Exit:** immutable close; no unauthorized salary or unapproved overtime.

## Phase 7 — Documents and notifications
Private object storage, categories/visibility/version/access logs, notification center, transactional outbox, retries/idempotency.
**Exit:** authorized document and event notification workflows.

## Phase 8 — Frontend and reports
Role/scope dashboards; employee, leave, shift, attendance, compensation screens; filters/exports/responsive accessibility; frontend tests.
**Exit:** no core workflow depends on placeholder screen or direct API call.

## Phase 9 — SaaS and support
Plans/trial/subscription/employee-count snapshot; manual payment and receipt review; grace/cancellation; support tickets; Super Admin panel with controlled support access.
**Exit:** trial-to-paid, past-due, cancellation and restore verified.

## Phase 10 — Pilot/production
Security review, tenant tests, clean migration/recovery plan, backup restore (RPO 24h/RTO 8h), monitoring/runbooks, legal review for KVKK/leave/overtime/retention, pilot with office and shift customers.
**Release gate:** no P0; P1 journeys pass; tests pass; tenant isolation verified; restore drill succeeds; no core placeholder.

## Priority
P0: data leak/loss, unauthorized access, tenant boundary or destructive integrity issue; blocks release. P1: core workflow broken; fix before MVP. P2: secondary issue with workaround. P3: polish.
