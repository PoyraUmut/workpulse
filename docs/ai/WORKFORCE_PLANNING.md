# Workforce Planning — Implementation Assessment

## Scope

This workstream completes monthly workforce planning for the MVP's mixed customer base: standard-hours office teams and shift-based operations. It does not reopen database-upgrade work, payroll scope, or production deployment work.

## Existing capabilities verified on main

- Shift templates and assignments are implemented.
- Assignment creation supports one-off, weekly weekday recurrence, monthly day-of-month recurrence, and bulk employee assignment.
- Overnight shifts are represented by an end timestamp on the following day when the template end time is not after its start time.
- Active assignment overlaps are rejected in the service and protected by a PostgreSQL exclusion constraint.
- Approved leave conflicts block shift assignment.
- Future assignment edits preserve history by deactivating the prior row and creating a replacement; cancellation deactivates rather than deletes.
- Shift assignments snapshot start/end and break duration.
- Attendance derives late, early-departure and overtime metrics from a matching shift.
- Existing PostgreSQL-backed integration coverage verifies recurring shift assignment and attendance integration.

## Confirmed gaps

1. Employee work mode foundation is now implemented in V50 and employee create/update/read APIs: STANDARD, SHIFT, FLEXIBLE and REMOTE. Existing employees are backfilled to SHIFT. The employee admin form can now select and display the work mode. Work mode does not change authorization scope.
2. Organization settings now persist configurable working weekdays in V51, defaulting existing and new organizations to Monday–Friday. Existing start/end times remain the standard daily hours and the settings API returns and updates the selected weekdays. A dedicated settings UI is not present in the current frontend tree.
3. The daily attendance summary now includes STANDARD and REMOTE employees on configured working weekdays, excluding approved leave, non-employment dates and employees with an active shift assignment that day. FLEXIBLE employees are not inferred absent. The full monthly view still needs to unify these expectations with actual attendance and coverage.
4. The shift page fetches a fixed first page of assignments (200 for organization view, 100 for employee view) and groups only those records into a month calendar. It is not a reliable date-range calendar query for larger organizations or long histories.
5. There is no unified monthly staffing view combining standard-hours expected work, shift assignments, approved leave, actual attendance, and unfilled/planned coverage.
6. Existing monthly recurrence creates repeated individual assignments, but there is no month-level coverage/shortage summary or staffing target per branch/department.

## Required implementation sequence

### WF-1 — Work mode and standard schedule foundation
- [x] Add an employee work mode enum: STANDARD, SHIFT, FLEXIBLE, REMOTE.
- [x] Preserve existing behavior for historical employees by migrating existing rows to SHIFT; do not silently reinterpret existing shift-based records as office schedules.
- [x] Allow Admin to set and update work mode through employee APIs and the employee workspace.
- [x] Add organization standard working weekdays and retain existing organization working-hours start/end as the default standard schedule.
- [x] Keep remote employees on their primary branch/department; remote status does not grant a different authorization scope.
- [x] Define FLEXIBLE as attendance tracked without automatic fixed-hours absence inference until an explicit flexible schedule is configured.

### WF-2 — Date-range scheduling API and calendar
- Add bounded date-range queries for shift assignments; include overnight assignments that overlap the requested range even if they began on the preceding date.
- Replace fixed-size calendar fetching with a query keyed by visible calendar range.
- Preserve manager direct-report-only access and tenant scoping.
- Keep historical assignments read-only and future changes history-preserving.

### WF-3 — Unified monthly workforce plan
- Provide a month query that returns per-day expected headcount/hours, shift coverage, approved leave, attendance, and gaps.
- For STANDARD and REMOTE employees, derive expected working days from the configured organization weekdays and standard hours, excluding approved leave and non-employment dates.
- For SHIFT employees, derive expected work from active shift assignments, excluding approved leave.
- For FLEXIBLE employees, show planned/recorded data without labeling a day absent when no explicit schedule exists.
- Support branch, department, work mode and employee filters.
- Distinguish "no planned work" from absence; never infer absence from missing schedule.
- Keep tenant filters in every repository query and apply existing role scope: Manager only sees explicitly assigned direct reports; Admin sees the organization.

### WF-4 — Validation and exit criteria
- PostgreSQL integration tests for standard-hours office attendance expectations, shift workers, remote workers, flexible workers, approved leave, overnight shifts, employment start/end boundaries, and mixed organizations.
- Negative tenant-isolation and Manager direct-report tests for every new endpoint.
- Frontend tests for month navigation, range cache keys, empty schedules, mixed work modes and large result sets.
- CI passes before the workstream is marked complete.

## Non-goals

- Do not introduce a microservice, separate database, Redis or message broker.
- Do not add automated AI scheduling or optimization in this MVP slice.
- Do not treat a branch or department filter as an authorization grant.
- Do not modify payroll/statutory calculations as part of this workstream.
- Do not claim production readiness from CI-only verification.
