# Product Requirements — WorkPulse

## Vision
WorkPulse is a straightforward multi-tenant HR/workforce SaaS for SMBs initially targeting 10–100 employees. It supports standard-hours office teams and shift-based operations. Responsive web is the MVP client; Turkish UI, English identifiers, localization-ready. Modular monolith and shared PostgreSQL database. No native app or statutory payroll in MVP.

## Roles
- Platform Super Admin: plans, subscriptions, payment review and support; no default tenant-private-data access.
- Company Owner: full access to own organization and subscription.
- Admin/HR: HR operations; sensitive salary access requires explicit permission.
- Manager: assigned branch/department scope; no salary access by default.
- Employee: own profile, shifts, attendance, leave, permitted documents and published pay summary.
No separate Department Manager role; use Manager with scopes.

## MVP modules
Organization setup; branches/departments; employee lifecycle; leave policies/requests/balances; work schedules and shifts; attendance and corrections; basic compensation summaries; documents; in-app/email notifications; dashboards/reports/exports; monthly period close; 30-day trial, subscriptions, manual payments and support tickets.

Performance review exists in backend but is not a core MVP commitment unless scope is revised. Recruitment, assets, training, expenses, e-signature, OCR, push/SMS/WhatsApp, native apps, accounting and statutory payroll are deferred.

## Organization and employee rules
- Organization is tenant boundary; multiple branches supported.
- Each employee has one primary branch and department; General is fallback. Departments may be organization-wide or branch-specific.
- At most one optional direct manager; same tenant, may be in another branch.
- Remote employees retain primary branch. Temporary work elsewhere does not change assignment.
- Branch/department/manager changes use effective-dated assignment history; preserve operational history.
- User login and Employee profile are distinct. Employee contact email is optional and separate from globally unique login email.
- Employee may exist without login; Owner user may exist without employee profile.
- Statuses: Invited, Active, Inactive, Archived. Leave is not employment status.
- Rehire closes prior employment period and creates a new one; termination disables access and archives, never hard-deletes history.

## Leave and scheduling
- Configurable leave types/policies; request, approve, reject, cancel, balance and calendar.
- Pending/rejected requests do not deduct confirmed balance. Approval posts one ledger transaction if policy requires; cancellation reverses it.
- Policy version and calculated amount are snapshotted. Support day/hour units and schedule/weekend/holiday-aware calculation.
- Legal rules require current Turkish legal review; do not hard-code assumptions.
- Work modes: STANDARD, SHIFT, FLEXIBLE, REMOTE. Standard-hours companies need not create shifts.
- Shift templates and assignments support weekly/monthly planning, recurring patterns and overnight shifts.
- No planned shift is not absence; approved leave is not absence. Historical schedule snapshots remain stable.

## Attendance and compensation
- Employee clocks in/out for self; server timestamps authoritative. Prevent duplicate open sessions; support breaks and overnight sessions.
- Missing checkout remains incomplete; never invent time. Corrections preserve original events and create audited adjustments.
- Late/early/overtime compare against effective schedule, not fixed eight hours. Overtime needs approval before compensation.
- Compensation summary = base + approved additions - approved deductions. Use effective-dated salary history.
- This is not statutory payroll: no tax, SGK, statutory net pay, bank transfer or accounting integration.
- Salary is sensitive; Manager has no default access. Closed periods immutable; corrections require approval and adjustment records.

## Documents, notifications, reporting
- Documents private by default; employee/manager, HR-only, employee-only and restricted visibility.
- Target private object storage; authorize before short-lived download URL; version/archive and access log.
- MVP notifications are in-app and email. Email failure must not roll back business transaction; use outbox, retries and idempotency.
- Reports cover employees, attendance, leave, shifts, overtime and monthly attendance/pay summary. CSV/Excel export.
- Fixed role-specific dashboards; basic filters only (date, branch, department, employee, status/type); no drag/drop dashboard builder.

## SaaS and support
- 30-day trial, prevent duplicate trial per business, all features enabled.
- After expiry restrict normal operations to subscription/payment/support/export; preserve data.
- Billing counts active employees at period start. Invited-not-activated, inactive and archived excluded; mid-period hires count next period.
- Monthly/annual plans; pricing and discount values open.
- MVP payment via manual EFT/bank transfer; receipt is not approval. Super Admin reviews.
- Seven-day grace; reminder seven days before due; cancellation at paid-period end; no automatic data deletion.
- Support tickets only; no separate feedback/feature request module. Owner/Admin/HR create tickets; others contact their admin.

## UX
Light theme, dark navy/anthracite navigation, light content, responsive web. Resumable setup wizard: company, branches, departments, work schedule, leave policy, managers, employees. Single-branch and standard-hours customers can skip irrelevant steps.

## Open decisions
Pricing/plan limits; legal defaults and retention; object-storage and email vendor; payment provider timing; whether performance review enters MVP.

## Payroll and shift completion details

### Payroll

- Employee salary history is effective-dated. Payroll creation selects the salary effective during the payroll month and snapshots it on the payroll record.
- Salary changes made from the employee profile are also written to salary history.
- Payroll adjustments are immutable, auditable records with pending, approved, and rejected states.
- Approved adjustments for pending open-period payrolls update that payroll. Adjustments for paid or closed periods are carried to the next available open period without changing the original payroll.
- Employees can print their own payslip or save it as PDF through the browser print dialog.
- Statutory tax, social-security, withholding, and bank-transfer calculations remain outside the MVP.

### Shifts and attendance

- Shift templates are manageable from the shift workspace. Assignment start/end times and break duration are snapshotted from the selected template.
- Overnight shifts are supported. Recurring assignments support weekly weekday patterns and monthly day-of-month patterns, limited to 90 days.
- Bulk assignment to multiple employees is supported and remains transactional.
- Assignment creation and updates are blocked when they overlap an employee's approved leave or another active assignment.
- The shift workspace includes a monthly calendar, assignment history, and organization-level counts for upcoming, in-progress, and completed assignments.
- Attendance records track early-departure minutes against the planned shift end.
- Daily absence reporting counts only active employees with a planned shift and excludes employees on approved leave. Employees without a planned shift are not treated as absent.
