# WorkPulse Pilot Acceptance Checklist

**Purpose:** execute the same minimum acceptance set with one office-hours pilot organization and one shift-based pilot organization.
**Status:** scenarios prepared; no real pilot organization or production environment has been exercised yet.
**Rule:** use test employees and non-production data until production access, privacy notices and operator readiness are approved. Record evidence without exporting unnecessary employee personal data.

## 1. Before either pilot

- [ ] Deploy the release candidate to the intended pilot environment and record commit SHA.
- [ ] Confirm HTTPS, application health, database connectivity, R2 object access and SMTP delivery with test accounts.
- [ ] Confirm organization owner/admin accounts and MFA enrollment.
- [ ] Confirm each employee has exactly one primary branch and one primary department; create/use the default “Genel” department where needed.
- [ ] Create test users for owner/admin, HR/manager and employee roles. Confirm manager relationships are limited to one direct manager per employee.
- [ ] Confirm branch-scoped permissions and organization isolation using two separate test organizations.
- [ ] Record the test date, operator, build SHA and any deviations.

## 2. Common organization and invitation journey

- [ ] Owner creates the organization and completes required organization setup.
- [ ] Owner/admin creates branches and departments, including the default department if applicable.
- [ ] Admin invites an employee and the employee completes account activation.
- [ ] Employee signs in, enrolls MFA if required by role, and sees only permitted navigation and own employee information.
- [ ] An account from a second organization cannot read or mutate the first organization's records.
- [ ] Deactivated/archived employee access is closed while permitted historical records remain available to authorized roles.

**Pass criteria:** invitation and activation complete; role navigation and data access match permissions; cross-organization access is denied; employee archive preserves required history.

## 3. Office-hours organization

Use a representative office with a fixed weekday schedule and at least one branch.

### Leave
- [ ] Employee submits a leave request with valid dates.
- [ ] Manager/authorized HR reviews and approves or rejects it.
- [ ] Employee sees the resulting status; unauthorized employees cannot decide another employee's request.
- [ ] Leave balances/history and relevant calendar/attendance effects are consistent.

### Attendance and monthly close
- [ ] Employee records the supported self-service clock-in and clock-out actions.
- [ ] Authorized manager reviews attendance and submits a correction through the supported workflow where needed.
- [ ] HR reviews the month, resolves pending items and closes the branch period.
- [ ] After close, ordinary users cannot silently change closed-period records; authorized correction path is traceable.

### Payroll and documents
- [ ] Authorized payroll role creates/reviews the applicable payroll period and wage/payment information.
- [ ] Employee can view only their own permitted pay information.
- [ ] Employee uploads a permitted document; authorized manager/HR can view it, while unauthorized roles cannot.
- [ ] Organization owner can export the permitted organization data set and the export is checked for expected categories.

**Pass criteria:** leave, attendance, close, payroll visibility, document access and export are internally consistent and respect role/branch boundaries.

## 4. Shift-based organization

Use a representative operation with rotating shifts, at least one branch and multiple departments.

### Workforce and shift planning
- [ ] Create the monthly workforce plan for the branch and relevant departments.
- [ ] Assign employees to shifts and verify schedule visibility for employees and managers.
- [ ] Verify recurring shift plans where used.
- [ ] Manager changes a shift and the affected employee sees the updated assignment.
- [ ] Check that an employee is not assigned conflicting shifts and that the plan respects configured working days/rest periods.

### Attendance, leave and close
- [ ] Employees record attendance against their assigned work.
- [ ] Manager reviews exceptions and uses the supported correction request/approval path.
- [ ] Submit and decide a leave request that overlaps a planned shift; verify the plan and attendance views remain consistent.
- [ ] HR reviews shift, attendance and leave records and closes the branch period.
- [ ] Verify closed-period restrictions and traceable authorized corrections.

### Payroll and documents
- [ ] Review shift-related work records used by the supported payroll workflow.
- [ ] Verify employee pay visibility remains self-only.
- [ ] Verify document upload and role-restricted access as in the office scenario.

**Pass criteria:** monthly shift plan, assignments, changes, attendance, leave and period close agree; no conflicting assignments or unauthorized edits are observed.

## 5. Defect severity and decision

- **P0:** data exposure across organizations/roles, material data loss/corruption, or service unavailable for core users. Pilot is blocked.
- **P1:** a core journey cannot be completed or produces materially incorrect attendance, leave, shift or payroll results. Pilot is blocked until fixed and retested.
- **P2/P3:** non-blocking issue with a documented workaround; record owner and target date. Do not expand scope to address cosmetic preferences during acceptance.

For each defect record: scenario ID, build SHA, role, branch, expected result, actual result, sanitized evidence, severity, owner, fix commit and retest outcome.

## 6. Pilot sign-off

### Office pilot
- Organization / branch:
- Test date and build SHA:
- Operator:
- Result (pass / blocked / pass with accepted non-blocking issues):
- P0/P1 defects open:
- Pilot owner acceptance:

### Shift pilot
- Organization / branch:
- Test date and build SHA:
- Operator:
- Result (pass / blocked / pass with accepted non-blocking issues):
- P0/P1 defects open:
- Pilot owner acceptance:

### Final gate
- [ ] Both office and shift scenarios completed.
- [ ] No open P0/P1 defects.
- [ ] Evidence and deviations recorded.
- [ ] Legal/privacy review and production operations gates independently satisfied.
- [ ] Pilot scope, support contact and rollback/stop conditions agreed.

Passing this checklist is a controlled pilot acceptance record, not a legal compliance certification or proof of general-production readiness.
