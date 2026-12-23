# Database and Persistence

## Current schema
PostgreSQL with Hibernate schema validation; Flyway applies migrations.
1. `V1__init_clean.sql`: PostgreSQL dump-style baseline with organization, user, department, employee, attendance, leave, payroll, performance, shift, document, notification, role/permission, settings, holiday and audit tables.
2. `V2__alter_users_and_invitations.sql`: adds `employees.is_owner`, nullable `users.employee_id` and invitation token storage.

Never edit applied migrations. Add the next sequential migration. Validate against clean and upgraded PostgreSQL databases.

## Current model cautions
- Organization, User and Employee are distinct; `User.employee_id` nullable.
- Onboarding creates Organization, settings, roles, General department and ADMIN User; it does not create Employee.
- Existing employee email schema/code may conflict with target optional contact email; resolve via forward migration.
- Attendance is day-record oriented; insufficient for overnight/multiple sessions.
- Shift is template-like, not a full roster.
- Leave/Payroll lack target immutable balance ledger and locked monthly period.
- Invitation token currently stored raw; target is hashed and single-use.
- File metadata uses local filesystem storage; bytes are outside PostgreSQL.

## Target data model (conceptual, not implemented)
**People:** Organization, Branch, Department, User, Employee, EmploymentPeriod, EmployeeAssignment, InvitationToken(tokenHash/expiry/usedAt/revokedAt), UserScope. One active primary assignment per employee; no overlapping periods; same-tenant relations. Rehire closes prior period and creates new period/assignment.

**Leave:** LeaveType, versioned/effective-dated LeavePolicy, EmployeeLeaveBalance summary, LeaveRequest with policy/amount snapshot, LeaveApprovalHistory, immutable LeaveBalanceTransaction. Pending does not deduct; approval posts one idempotent transaction; cancellation posts reversal.

**Scheduling:** WorkSchedule, WorkScheduleDay, ShiftTemplate, ShiftAssignment(planned time snapshot, break, employee, branch, work date, status), WorkScheduleException. Org default -> branch override -> rare employee exception. No planned shift is not absence.

**Attendance:** session-based AttendanceRecord; immutable AttendanceEvent (CLOCK_IN/OUT, BREAK_START/END); AttendanceCorrectionRequest; AttendanceAdjustment; OvertimeApproval. One open session; server timestamps; preserve original events; support breaks and overnight.

**Compensation/close:** EmployeeCompensation, CompensationHistory, PayrollPeriod, PayrollRecord, PayrollItem, PayrollAdjustment, PeriodClose, PeriodCloseCheck, PeriodSnapshot, PeriodCorrectionRequest. Closed periods immutable; corrections use approved adjustments.

**Documents/notifications:** Document, DocumentCategory, DocumentVersion, DocumentAccessLog; Notification, NotificationPreference, NotificationDelivery, NotificationOutbox. Store object key/metadata, not file bytes; never persist presigned URL as identifier.

**SaaS:** SubscriptionPlan, Subscription, SubscriptionPeriod, PaymentRequest, Payment, SupportTicket, SupportMessage, SupportAttachment. Tenant-owned rows remain tenant-scoped; platform payment review is separate.

## General rules
UUID primary keys. Tenant-owned rows include organization ownership directly or through verified parent. Natural-key uniqueness is tenant-scoped. Avoid cascade delete for historical data. Effective-date policies, compensation, schedules and assignments. Use optimistic/transactional locking for balance and period close. Index tenant + common filters. Audit destructive/sensitive changes.
