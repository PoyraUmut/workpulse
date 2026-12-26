# Database and Persistence

## Current schema
PostgreSQL with Hibernate schema validation; Flyway applies migrations V1 through V49 on `main`. Never edit an applied migration; add the next sequential migration and validate both clean installation and upgrades from representative existing data.

Key later migrations include:
- V3–V5: branches and employee manager relationships.
- V6–V12: shift assignments, attendance snapshots/breaks/overtime/corrections and approved overtime payroll snapshot.
- V13–V16: leave cancellation/balance ledger, payroll period lifecycle and allowances.
- V17–V20: subscription trial/payment lifecycle, owner identity/export and support tickets.
- V21–V26: token revocation, email outbox, refresh tokens and MFA enrollment/recovery/limits.
- V27–V30: shift break snapshots, early departure, effective-dated salary history and payroll adjustments.
- V41–V44: composite foreign keys enforcing same-organization employee ownership for payroll, shift, attendance correction, leave ledger, document, invitation, department, primary branch and direct-manager relationships.
- V45: employment-period history, one-current-period-per-employee partial unique index, same-organization employee FK, period date checks and legacy inactive employee backfill with unknown termination dates explicitly marked estimated.
- V46: effective-dated branch/department/manager assignment history, same-organization composite FKs to employee/branch/department/manager, one-current-assignment partial unique index and legacy snapshot rows for active employees. Assignment changes from V46 onward are recorded; pre-V46 assignment transitions cannot be reconstructed.
- V47: subscription payment period start/end, billed employee-count snapshot and capture timestamp. Employee counts are derived from employment periods as of the billing period's organization-local start date; unknown legacy termination dates are excluded rather than guessed. Previously approved payments are retained without fabricated historical snapshots.
- V48: shift notification support.
- V49: nullable `users.full_name` for workspace owner registration details.
- V31–V40: statutory payroll legal parameters, progressive tax brackets, employee payroll profiles, immutable calculation snapshots, prior-employer withholding, employer incentive rates, minimum-wage exemption settings, non-cash benefits, legal-profile snapshots and monthly minimum-wage tax-base snapshots. V37 adds/backfills monthly minimum-wage tax bases; V38 adds the effective-dated 2026 meal SGK exemption change; V39 sets the 2026 employer SGK-only rate to 21.75%, with employer unemployment calculated separately; V40 snapshots actual benefit-eligible workday counts.

## Current model cautions
- Organization, User and Employee are distinct; `User.employee_id` is nullable.
- Tenant-owned records must be scoped through organization ownership at every read/write path.
- Employee payroll profiles are tenant-scoped and contain statutory profile selections; statutory snapshots retain the rule/profile inputs used for each payroll.
- Legal parameters and tax brackets are year/effective-date data. A new year must not reuse stale prior-year rates. Missing required rules must block statutory payroll calculation.
- Historical payrolls and statutory snapshots must not be rewritten by later profile or legal-parameter edits. Corrections should use explicit approved adjustments and period controls.
- Attendance remains day-record oriented and does not yet represent all multiple-session or exceptional schedule cases.
- S3-compatible storage uses private object keys; file bytes are outside PostgreSQL. Object lifecycle, malware scanning, real integration and restore remain operational gaps.

## General rules
UUID primary keys. Tenant-owned rows include organization ownership directly or through a verified parent. Natural-key uniqueness is tenant-scoped. Avoid cascade delete for historical data. Effective-date policies, compensation, schedules and assignments. Use optimistic/transactional locking for balance and period close. Index tenant + common filters. Audit destructive/sensitive changes.
