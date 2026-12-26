# Workforce Planning — Implementation Assessment

**Status:** implementation complete for the current MVP scope; production/pilot verification remains open.
**Verified code baseline:** `main` commit `e3c5a1b` (2026-12-26).

## Implemented capabilities

### Work modes and standard schedules
- Employee work modes: `STANDARD`, `SHIFT`, `FLEXIBLE`, and `REMOTE`, exposed by employee create/update/read APIs and the employee workspace.
- V50 adds `employees.work_mode`; existing employees are backfilled to `SHIFT` to preserve their prior scheduling behavior.
- V51 adds configurable organization working weekdays, defaulting to Monday–Friday. Standard daily start/end times are stored in organization settings.
- Organization settings have GET/PUT APIs and an Admin-facing settings page.
- STANDARD and REMOTE employees are expected on configured weekdays. Approved leave, employment-period boundaries and an active shift assignment prevent duplicate or invalid expectations.
- FLEXIBLE employees are not automatically marked absent without an explicit fixed schedule.

### Shift calendar and assignment behavior
- Shift templates and assignments support one-off, weekly weekday recurrence, monthly day-of-month recurrence and bulk employee assignment.
- Overnight shifts use an end timestamp on the following day.
- Active assignment overlaps are rejected in the service and by a PostgreSQL exclusion constraint.
- Approved leave conflicts block shift assignment.
- Future edits preserve history by deactivating the previous assignment and creating a replacement; cancellation deactivates rather than deletes.
- Shift assignments snapshot start/end and break duration.
- Bounded date-range calendar endpoints support organization, employee and Manager direct-report scopes. The query includes overnight assignments overlapping the selected range and is bounded to 62 days.
- The frontend calendar requests the visible date range instead of relying on a fixed first page of assignments.

### Unified monthly workforce plan
- Admin dashboard has a month-selectable monthly workforce report.
- The report combines standard-hours expectations, active shift assignments, approved leave, actual attendance, planned/actual hours, staffing gaps and attendance rate.
- Future dates contribute planned employee-days and hours but are not counted as absences or included in the attendance-rate denominator.
- Filters are available for branch, department, work mode and individual employee. They are applied to the report calculations, not only to the displayed rows.
- Branch, department and employee filter IDs are checked against the active organization before report generation. The report endpoint remains Admin-only; branch/department filters do not grant additional authorization.
- Work mode semantics are explicit: STANDARD/REMOTE use configured weekdays and standard hours; SHIFT uses active assignments; FLEXIBLE does not infer absence without a fixed schedule.
- The monthly report endpoint is `GET /api/v1/reports/attendance/monthly-plan` with required `year` and `month`, and optional `branchId`, `departmentId`, `workMode`, and `employeeId`.

## Validation status

- Backend CI passed on `e3c5a1b`: 319 tests, zero failures; PostgreSQL migration/constraint integration tests, LocalStack S3 compatibility tests, Mailpit SMTP test and backend-connected Playwright registration/MFA/dashboard test passed.
- Frontend CI passed on the same commit: frontend tests, production build, preview smoke checks, Playwright browser tests and lint passed.
- The representative historical migration upgrade fixture currently exercises V40 through the latest schema version in CI; see `docs/ai/TESTING.md` for the exact fixture coverage and remaining legacy-data cases.
- Live pilot verification with a standard-hours office organization and a shift-based organization is still required. CI does not prove that customer working policies, real attendance data or month-close operations are correct in production.

## Remaining limitations and operational checks

- FLEXIBLE employees require an explicitly configured schedule before absence can be inferred; this MVP does not invent one.
- Monthly reporting uses each employee's primary branch and department for the selected report. It does not yet reconstruct historical branch/department membership for each day from effective-dated assignment history.
- No staffing target/required headcount per role or AI-based schedule optimization is included.
- The 62-day calendar range limit is intentional; larger requests must be split into smaller ranges.
- Run office and shift-company pilot scenarios, including overnight shifts, approved leave, employee transfers, offboarding, month-end close and corrections, before a public release.

## Non-goals

- Do not introduce microservices, a separate database, Redis or a message broker.
- Do not add automated AI scheduling or optimization in this MVP slice.
- Do not treat a branch or department filter as an authorization grant.
- Do not modify statutory payroll calculations as part of this workstream.
- Do not claim production readiness from CI-only verification.
