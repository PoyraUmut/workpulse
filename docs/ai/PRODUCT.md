# Product Requirements — WorkPulse

## Vision
WorkPulse is a straightforward multi-tenant HR/workforce SaaS for SMBs initially targeting 10–100 employees. It supports standard-hours office teams and shift-based operations. Responsive web is the MVP client; Turkish UI, English identifiers, localization-ready. Modular monolith and shared PostgreSQL database. The MVP includes internal Turkish statutory payroll calculation for the supported legal profiles; it does not include electronic declaration filing or accounting integrations.

## Roles
- Platform Super Admin: plans, subscriptions, payment review and support; no default tenant-private-data access.
- Company Owner: full access to own organization and subscription.
- Admin/HR: HR operations; sensitive salary access requires explicit permission.
- Manager: may manage only explicitly assigned direct reports in the MVP; branch and department are employee attributes and filters, not independent access grants. No salary access by default.
- Employee: own profile, shifts, attendance, leave, permitted documents and published pay summary.
No separate Department Manager role. MVP Manager authorization is direct-report-only; branch/department-scoped manager permissions are deferred until explicitly implemented and tested.

## MVP modules
Organization setup; branches/departments; employee lifecycle; leave policies/requests/balances; work schedules and shifts; attendance and corrections; compensation and Turkish statutory payroll calculations for supported profiles; documents; in-app/email notifications; dashboards/reports/exports; monthly period close; 30-day trial, subscriptions, manual payments and support tickets.

Performance review exists in backend but is not a core MVP commitment unless scope is revised. Recruitment, assets, training, expenses, e-signature, OCR, push/SMS/WhatsApp, native apps and accounting integrations are deferred.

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
- Payroll is calculated server-side from gross earnings. Employees see only their own published payslips; managers do not gain team salary access by default.
- Closed periods are immutable; corrections require approval and adjustment records.

## Documents, notifications, reporting
- Documents private by default; employee/manager, HR-only, employee-only and restricted visibility.
- Target private object storage; authorize before short-lived download URL; version/archive and access log.
- MVP notifications are in-app and email. Email failure must not roll back business transaction; use outbox, retries and idempotency.
- Reports cover employees, attendance, leave, shifts, overtime and monthly attendance/pay summary. CSV/Excel export.
- Fixed role-specific dashboards; basic filters only (date, branch, department, employee, status/type); no drag/drop dashboard builder.

## SaaS and support
- 30-day trial, prevent duplicate trial per business, all features enabled.
- After expiry restrict normal operations to subscription/payment/support/export; preserve data.
- Billing counts active employees at period start. Invited-not-activated, inactive and archived excluded; mid-period hires count next period. The implementation records each approved period's employee-count snapshot using effective-dated employment periods in the organization's timezone. Unknown legacy termination dates are excluded from the count rather than treated as verified active employment.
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
- Statutory calculations are part of the MVP for supported profiles and configured legal periods; the internal payslip is not a substitute for official declarations or professional legal/accounting review.

### Shifts and attendance
- Shift templates are manageable from the shift workspace. Assignment start/end times and break duration are snapshotted from the selected template.
- Overnight shifts are supported. Recurring assignments support weekly weekday patterns and monthly day-of-month patterns, limited to 90 days.
- Bulk assignment to multiple employees is supported and remains transactional.
- Assignment creation and updates are blocked when they overlap an employee's approved leave or another active assignment.
- The shift workspace includes a monthly calendar, assignment history, and organization-level counts for upcoming, in-progress, and completed assignments.
- Attendance records track early-departure minutes against the planned shift end.
- Daily absence reporting counts only active employees with a planned shift and excludes employees on approved leave. Employees without a planned shift are not treated as absent.

## Turkish statutory payroll scope

- Payroll uses effective-dated legal parameter sets and year-specific progressive wage income-tax brackets. Historical payrolls retain their original statutory calculation snapshot.
- Supported calculation flow: gross earnings, paid-day proration, SGK premium base limits, employee SGK and unemployment premiums, cumulative wage income-tax withholding, minimum-wage income-tax exemption, stamp tax and minimum-wage stamp-tax exemption, employer SGK/unemployment premiums, configured employer incentives, net pay and employer total cost.
- Employee monthly base salary is treated as gross salary. Employee payroll profiles capture standard 4/a or social-security-support status, selected employer incentive, meal and transport payment method, paid days, and previous-employer cumulative tax base/withholding for same-year transfers.
- Meal and transport exemptions are evaluated separately for income-tax and SGK bases; cash, meal-card, workplace-meal, public-transport-card and employer-transport methods are not interchangeable.
- Cash and in-kind benefits are separated: meal cards and public-transport cards are shown on the payslip but are not added to cash net pay. Workplace meals and employer shuttle services are not entered as cash allowances.
- Each statutory snapshot preserves the applied legal parameter ID, insurance type, incentive, benefit payment methods, paid days, minimum-wage exemption selection and previous-employer tax carryover. Recalculation uses the original snapshot settings rather than later profile edits.
- The browser preview does not estimate legal net pay. The server is authoritative. The employee payslip displays employee statutory deductions; administrators can inspect employer cost and statutory details.
- The 2026 legal parameter set is present. The 2027 gross minimum wage is 42,966.00 TL from 1 January 2027. The 2027 income-tax tariff and annual exemption parameters must be loaded from official publications before 2027 payroll can be calculated. The engine must fail closed when required year-specific rules or tax brackets are missing.
- The SGK meal-benefit exemption changed to 300 TL per eligible day effective 17 April 2026. V38 stores the pre/post-change legal rules and V40 uses completed attendance days to split April 2026 between the old 158 TL/23.65% and new 300 TL/100% meal-card rules. If no attendance records exist, April falls back to the earlier rule conservatively; this limitation must be shown to payroll administrators.
- Employer incentive eligibility is selected in the employee payroll profile; organization-level legal eligibility evidence/approval is not automated.
- No legal parameter administration/version approval screen exists; legal rates are currently seeded through migrations.
- Special regimes such as R&D incentives, apprentices, disability deductions, complex part-time insurance, foreign-worker exceptions, severance/notice pay and electronic Muhtasar/SGK declaration filing are not claimed as supported.
- The internal payslip is not a certified statutory declaration or accountant-approved filing. Legal parameters must be reviewed and updated each year by an authorized payroll/legal specialist.
