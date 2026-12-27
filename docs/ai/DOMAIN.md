# Domain Model and Business Rules

This describes target behavior. Current differences are in [CURRENT_STATE.md](CURRENT_STATE.md) and [DATABASE.md](DATABASE.md).

## Organization and people
Organization is tenant boundary; it owns branches and departments. Department may be organization-wide or branch-specific. Employee has one primary branch/department at a time (General fallback), and at most one optional same-tenant direct manager. In the MVP, Manager actions are restricted to explicitly assigned direct reports; branch/department membership alone does not grant access. Remote employees retain a primary branch. Transfers create effective-dated assignment history; never rewrite past records.

User is login identity; Employee is workforce profile. Employee contact email optional and separate from unique User login email. Employee may exist without User; Owner User may exist without Employee. One User belongs to one Organization in MVP. Employment statuses: INVITED, ACTIVE, INACTIVE, ARCHIVED. Rehire closes old EmploymentPeriod and creates new period/assignment; termination records date/reason, disables login, reviews pending leave/future shifts and archives without deleting history.

## Leave
Statuses PENDING, APPROVED, REJECTED, CANCELLED. Validate range, overlap, policy, balance and schedule. Pending/rejected does not deduct confirmed balance. Approval posts one ledger transaction when policy requires. Cancellation creates reversal. Record approval history and audit. Policy is versioned/effective-dated; snapshot policy and amount. Support DAY/HOUR. Weekend, holiday, shift, night work, hire date, accrual and carry-over are policy-driven; legal defaults require qualified review.

## Scheduling
Work modes STANDARD, SHIFT, FLEXIBLE, REMOTE. Hierarchy organization default -> branch override -> limited employee exception. ShiftTemplate defines start/end, overnight flag, break and status. ShiftAssignment binds employee/template/branch/work date with planned-time snapshot. Support weekly/monthly, recurring, bulk assignment and publish notifications. Validate overlap, leave and scope. No planned shift is not absence; approved leave is not absence. Historical schedule changes do not recalculate closed periods.

## Attendance
Session/event model, not one row per calendar day. Events CLOCK_IN, CLOCK_OUT, BREAK_START, BREAK_END; server time authoritative. One open session; valid order; multiple breaks. Persist UTC, display organization timezone. Missing checkout is INCOMPLETE; never invent time. Employee correction request with reason; reviewer approves/rejects. Preserve original events and append adjustment. Compare to effective schedule. One shared service calculates worked/break/late/early/overtime. Overtime is schedule/policy-based, not fixed 480 minutes; approval required before payroll. Absence considers employment, schedule, approved leave, holidays and attendance.

## Compensation, statutory payroll and period close
Compensation is effective-dated. The MVP includes internal Turkish statutory payroll calculations for supported 4/a and social-security-support profiles using year-specific legal parameter snapshots. The calculation flow and explicit exclusions are defined in `PRODUCT.md`; the internal payslip is not an official declaration, SGK filing or accountant-approved document. Legal parameters and supported profiles require authorized annual payroll/legal review. Unsupported special regimes must not be represented as supported.

Approved additions and deductions are auditable payroll adjustments. Salary data is sensitive: Owner full access; Admin/HR only with explicit permission; Manager has no default salary access; Employee sees only their own published payslip. Closed periods are immutable; corrections require the approved adjustment flow and audit history. No bank transfer or accounting integration is included in the MVP.

Branch-level monthly close; Owner sees consolidated status. Statuses OPEN, UNDER_REVIEW, CLOSED, CORRECTION_PENDING, REOPENED. Checks: incomplete attendance, pending corrections/leave, shift conflicts, missing schedules, unapproved overtime, unprocessed compensation. Close creates snapshot; correction requires reason, approval, before/after and audit.

## Documents and notifications
Categories include employment, personal, leave, education, other; custom categories allowed. Visibility: employee+authorized manager, HR-only, employee-only, restricted. Private object storage target; authorize before download; log access; version/archive. Notifications in-app/email for invitation, leave, shifts, attendance correction, compensation publication and support. Delivery asynchronous/idempotent/retryable; email failure does not roll back business action.

## Dashboard and reports
Fixed role dashboards; basic filters date/branch/department/employee/status/type. Reports employees, attendance, leave, shifts, overtime, monthly attendance/pay; CSV/Excel export requires permission and audit. Approved leave is not absence; no planned shift is not absence; pending/rejected leave no deduction; only approved overtime enters compensation; closed-period corrections use adjustment flow; all calculations enforce tenant/scope.

## Subscription and support
30-day trial, one per business. Expired trial restricts normal operations to subscription/payment/support/export and preserves data. Billing counts active employees at period start; invited, inactive and archived excluded; mid-period hires count next period. Monthly/annual plans; pricing open. Manual EFT/bank payment; receipt is not approval. Seven-day grace and reminder seven days before due. Cancellation at paid-period end; no auto-delete. Support tickets only; Owner/Admin/HR create; others route via admin. No separate feature-request module.
