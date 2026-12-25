package com.workpulse.tenant;

import com.workpulse.employee.repository.EmployeeEmploymentPeriodRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("dev")
@Transactional
class TenantRelationshipMigrationIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EmployeeEmploymentPeriodRepository employmentPeriodRepository;

    @Test
    void shouldRejectShiftAssignmentWhenShiftBelongsToAnotherOrganization() {
        UUID organizationId = insertOrganization("Shift Owner");
        UUID otherOrganizationId = insertOrganization("Other Shift Owner");
        UUID employeeId = insertEmployee(organizationId);
        UUID shiftId = insertShift(otherOrganizationId);
        LocalDateTime now = LocalDateTime.now();

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                insert into shift_assignments
                    (id, employee_id, shift_id, organization_id, start_at, end_at, active, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(), employeeId, shiftId, organizationId,
                now.plusDays(1), now.plusDays(1).plusHours(8), true, now, now
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectAttendanceCorrectionForDifferentEmployeeThanAttendanceOwner() {
        UUID organizationId = insertOrganization("Attendance Tenant");
        UUID attendanceOwnerId = insertEmployee(organizationId);
        UUID correctionOwnerId = insertEmployee(organizationId);
        UUID attendanceId = insertAttendance(attendanceOwnerId);
        LocalDateTime now = LocalDateTime.now();

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                insert into attendance_correction_requests
                    (id, attendance_id, employee_id, organization_id, requested_check_in,
                     requested_check_out, reason, status, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(), attendanceId, correctionOwnerId, organizationId,
                now.minusHours(1), now.plusHours(7), "Tenant integrity test", "PENDING", now, now
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectLeaveBalanceEntryWhenEmployeeAndOrganizationDoNotMatch() {
        UUID organizationId = insertOrganization("Leave Entry Owner");
        UUID otherOrganizationId = insertOrganization("Other Leave Owner");
        UUID employeeId = insertEmployee(organizationId);
        LocalDateTime now = LocalDateTime.now();

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                insert into leave_balance_entries
                    (id, organization_id, employee_id, leave_year, entry_type, days_delta, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(), otherOrganizationId, employeeId, LocalDate.now().getYear(),
                "ALLOCATION", 14, now, now
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectLeaveBalanceEntryLinkedToAnotherEmployeesLeaveRequest() {
        UUID organizationId = insertOrganization("Leave Request Owner");
        UUID leaveOwnerId = insertEmployee(organizationId);
        UUID ledgerOwnerId = insertEmployee(organizationId);
        UUID leaveRequestId = insertLeaveRequest(leaveOwnerId);
        LocalDateTime now = LocalDateTime.now();

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                insert into leave_balance_entries
                    (id, organization_id, employee_id, leave_year, entry_type, days_delta,
                     leave_request_id, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(), organizationId, ledgerOwnerId, LocalDate.now().getYear(),
                "USAGE", -1, leaveRequestId, now, now
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldInstallShiftAttendanceAndLeaveTenantConstraints() {
        Integer constraintCount = jdbcTemplate.queryForObject(
                """
                select count(*)
                from pg_constraint
                where conname in (
                    'fk_shift_assignment_employee_org',
                    'fk_shift_assignment_shift_org',
                    'fk_attendance_correction_employee_org',
                    'fk_attendance_correction_attendance_employee',
                    'fk_leave_balance_employee_org',
                    'fk_leave_balance_request_employee'
                )
                """,
                Integer.class
        );

        assertThat(constraintCount).isEqualTo(6);
    }


    @Test
    void shouldRejectEmployeeAssignedToDepartmentFromAnotherOrganization() {
        UUID organizationId = insertOrganization("Employee Department Owner");
        UUID otherOrganizationId = insertOrganization("Other Department Owner");
        UUID employeeId = insertEmployee(organizationId);
        UUID otherEmployeeId = insertEmployee(otherOrganizationId);
        UUID departmentId = jdbcTemplate.queryForObject(
                "select department_id from employees where id = ?", UUID.class, otherEmployeeId);
        UUID branchId = jdbcTemplate.queryForObject(
                "select branch_id from employees where id = ?", UUID.class, employeeId);

        assertThatThrownBy(() -> insertEmployeeWithRelationships(
                organizationId, departmentId, branchId, null
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectEmployeeAssignedToBranchFromAnotherOrganization() {
        UUID organizationId = insertOrganization("Employee Branch Owner");
        UUID otherOrganizationId = insertOrganization("Other Branch Owner");
        UUID employeeId = insertEmployee(organizationId);
        UUID otherEmployeeId = insertEmployee(otherOrganizationId);
        UUID departmentId = jdbcTemplate.queryForObject(
                "select department_id from employees where id = ?", UUID.class, employeeId);
        UUID branchId = jdbcTemplate.queryForObject(
                "select branch_id from employees where id = ?", UUID.class, otherEmployeeId);

        assertThatThrownBy(() -> insertEmployeeWithRelationships(
                organizationId, departmentId, branchId, null
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectEmployeeAssignedToManagerFromAnotherOrganization() {
        UUID organizationId = insertOrganization("Employee Manager Owner");
        UUID otherOrganizationId = insertOrganization("Other Manager Owner");
        UUID employeeId = insertEmployee(organizationId);
        UUID managerId = insertEmployee(otherOrganizationId);
        UUID departmentId = jdbcTemplate.queryForObject(
                "select department_id from employees where id = ?", UUID.class, employeeId);
        UUID branchId = jdbcTemplate.queryForObject(
                "select branch_id from employees where id = ?", UUID.class, employeeId);
        jdbcTemplate.update("update employees set is_manager = true where id = ?", managerId);

        assertThatThrownBy(() -> insertEmployeeWithRelationships(
                organizationId, departmentId, branchId, managerId
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldInstallEmployeeDepartmentBranchAndManagerTenantConstraints() {
        Integer constraintCount = jdbcTemplate.queryForObject(
                """
                select count(*)
                from pg_constraint
                where conname in (
                    'fk_employees_department_org',
                    'fk_employees_branch_org',
                    'fk_employees_manager_org'
                )
                """,
                Integer.class
        );

        assertThat(constraintCount).isEqualTo(3);
    }

    @Test
    void shouldRejectDocumentAssignedToEmployeeFromAnotherOrganization() {
        UUID organizationId = insertOrganization("Document Owner");
        UUID otherOrganizationId = insertOrganization("Other Document Owner");
        UUID employeeId = insertEmployee(organizationId);
        LocalDateTime now = LocalDateTime.now();

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                insert into documents
                    (id, employee_id, organization_id, file_name, stored_file_name, file_type,
                     file_size, storage_path, category, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(), employeeId, otherOrganizationId, "contract.pdf",
                UUID.randomUUID() + ".pdf", "application/pdf", 1024L,
                "documents/tenant-test", "CONTRACT", now, now
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectInvitationAssignedToEmployeeFromAnotherOrganization() {
        UUID organizationId = insertOrganization("Invitation Owner");
        UUID otherOrganizationId = insertOrganization("Other Invitation Owner");
        UUID employeeId = insertEmployee(organizationId);

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                insert into invitation_tokens
                    (id, organization_id, employee_id, token, expires_at, used, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(), otherOrganizationId, employeeId, UUID.randomUUID().toString(),
                LocalDateTime.now().plusDays(1), false, LocalDateTime.now(), LocalDateTime.now()
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldInstallDocumentAndInvitationTenantConstraints() {
        Integer constraintCount = jdbcTemplate.queryForObject(
                """
                select count(*)
                from pg_constraint
                where conname in (
                    'fk_documents_employee_org',
                    'fk_invitation_employee_org'
                )
                """,
                Integer.class
        );

        assertThat(constraintCount).isEqualTo(2);
    }

    @Test
    void shouldRejectEmploymentPeriodForEmployeeFromAnotherOrganization() {
        UUID organizationId = insertOrganization("Employment Period Owner");
        UUID otherOrganizationId = insertOrganization("Other Employment Period Owner");
        UUID employeeId = insertEmployee(organizationId);
        LocalDateTime now = LocalDateTime.now();

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                insert into employee_employment_periods
                    (id, employee_id, organization_id, start_date, end_date, termination_reason,
                     end_date_estimated, is_current, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(), employeeId, otherOrganizationId, LocalDate.now(),
                null, null, false, false, now, now
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldInstallEmploymentPeriodHistoryConstraints() {
        Integer constraintCount = jdbcTemplate.queryForObject(
                """
                select count(*)
                from pg_constraint
                where conname in (
                    'fk_employee_employment_period_employee_org',
                    'ck_employee_employment_period_dates',
                    'ck_employee_employment_period_current',
                    'uk_employee_employment_period_start'
                )
                """,
                Integer.class
        );
        Integer currentIndexCount = jdbcTemplate.queryForObject(
                """
                select count(*)
                from pg_indexes
                where indexname = 'uk_employee_employment_period_current'
                """,
                Integer.class
        );

        assertThat(constraintCount).isEqualTo(4);
        assertThat(currentIndexCount).isEqualTo(1);
    }

    @Test
    void shouldRejectAssignmentHistoryForBranchFromAnotherOrganization() {
        UUID organizationId = insertOrganization("Assignment History Owner");
        UUID otherOrganizationId = insertOrganization("Other Assignment History Owner");
        UUID departmentId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID otherBranchId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        jdbcTemplate.update(
                "insert into departments (id, organization_id, name, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?)",
                departmentId, organizationId, "Assignment Department", "ACTIVE", now, now
        );
        jdbcTemplate.update(
                "insert into branches (id, organization_id, name, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?)",
                branchId, organizationId, "Assignment Branch", "ACTIVE", now, now
        );
        jdbcTemplate.update(
                "insert into branches (id, organization_id, name, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?)",
                otherBranchId, otherOrganizationId, "Other Assignment Branch", "ACTIVE", now, now
        );
        jdbcTemplate.update(
                """
                insert into employees
                    (id, first_name, last_name, email, phone, job_title, hire_date, is_owner,
                     salary, status, organization_id, department_id, branch_id, is_manager,
                     created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                employeeId, "Assignment", "Owner", employeeId + "@example.test", "5550000000",
                "Tester", LocalDate.now(), false, new BigDecimal("30000.00"), "ACTIVE",
                organizationId, departmentId, branchId, false, now, now
        );

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                insert into employee_assignment_history
                    (id, employee_id, organization_id, branch_id, department_id, manager_id,
                     effective_from, effective_to, is_current, legacy_snapshot, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(), employeeId, organizationId, otherBranchId, departmentId,
                null, LocalDate.now(), null, true, false, now, now
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldInstallEmployeeAssignmentHistoryConstraints() {
        Integer constraintCount = jdbcTemplate.queryForObject(
                """
                select count(*)
                from pg_constraint
                where conname in (
                    'fk_employee_assignment_history_employee_org',
                    'fk_employee_assignment_history_branch_org',
                    'fk_employee_assignment_history_department_org',
                    'fk_employee_assignment_history_manager_org',
                    'ck_employee_assignment_history_dates',
                    'ck_employee_assignment_history_current',
                    'uk_employee_assignment_history_start'
                )
                """,
                Integer.class
        );
        Integer currentIndexCount = jdbcTemplate.queryForObject(
                "select count(*) from pg_indexes where indexname = 'uk_employee_assignment_history_current'",
                Integer.class
        );

        assertThat(constraintCount).isEqualTo(7);
        assertThat(currentIndexCount).isEqualTo(1);
    }

    @Test
    void shouldCountEmployeesEmployedOnBillingPeriodStartAndExcludeUnknownLegacyEndDates() {
        UUID organizationId = insertOrganization("Billing Count Tenant");
        UUID activeEmployeeId = insertEmployee(organizationId);
        UUID inactiveLegacyEmployeeId = insertEmployee(organizationId);
        UUID closedEmployeeId = insertEmployee(organizationId);
        LocalDateTime now = LocalDateTime.now();

        insertEmploymentPeriod(activeEmployeeId, organizationId, LocalDate.of(2020, 1, 1), null, false, true, now);
        insertEmploymentPeriod(inactiveLegacyEmployeeId, organizationId, LocalDate.of(2019, 1, 1), null, true, false, now);
        insertEmploymentPeriod(closedEmployeeId, organizationId, LocalDate.of(2020, 1, 1), LocalDate.of(2026, 12, 10), false, false, now);

        long employeeCount = employmentPeriodRepository.countEmployeesEmployedOnDate(
                organizationId,
                LocalDate.of(2026, 12, 1)
        );

        assertThat(employeeCount).isEqualTo(2);
    }

    private void insertEmploymentPeriod(
            UUID employeeId,
            UUID organizationId,
            LocalDate startDate,
            LocalDate endDate,
            boolean endDateEstimated,
            boolean current,
            LocalDateTime timestamp
    ) {
        jdbcTemplate.update(
                """
                insert into employee_employment_periods
                    (id, employee_id, organization_id, start_date, end_date, termination_reason,
                     end_date_estimated, is_current, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(), employeeId, organizationId, startDate, endDate, null,
                endDateEstimated, current, timestamp, timestamp
        );
    }

    private UUID insertOrganization(String label) {
        UUID organizationId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        jdbcTemplate.update(
                """
                insert into organizations
                    (id, name, email, phone, timezone, currency, status, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                organizationId, label, organizationId + "@example.test",
                "5550000000", "Europe/Istanbul", "TRY", "ACTIVE", now, now
        );
        return organizationId;
    }

    private UUID insertEmployee(UUID organizationId) {
        UUID departmentId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        jdbcTemplate.update(
                """
                insert into departments (id, organization_id, name, status, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?)
                """,
                departmentId, organizationId, "Tenant Test", "ACTIVE", now, now
        );
        jdbcTemplate.update(
                """
                insert into branches (id, organization_id, name, status, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?)
                """,
                branchId, organizationId, "Tenant Test Branch " + branchId, "ACTIVE", now, now
        );
        jdbcTemplate.update(
                """
                insert into employees
                    (id, first_name, last_name, email, phone, job_title, hire_date, is_owner,
                     salary, status, organization_id, department_id, branch_id, is_manager,
                     created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                employeeId, "Test", "Employee", employeeId + "@example.test", "5550000000",
                "Tester", LocalDate.now(), false, new BigDecimal("30000.00"), "ACTIVE",
                organizationId, departmentId, branchId, false, now, now
        );
        return employeeId;
    }

    private UUID insertEmployeeWithRelationships(
            UUID organizationId,
            UUID departmentId,
            UUID branchId,
            UUID managerId
    ) {
        UUID employeeId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        jdbcTemplate.update(
                """
                insert into employees
                    (id, first_name, last_name, email, phone, job_title, hire_date, is_owner,
                     salary, status, organization_id, department_id, branch_id, manager_id,
                     is_manager, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                employeeId, "Tenant", "Relationship Test", employeeId + "@example.test",
                "5550000000", "Tester", LocalDate.now(), false, new BigDecimal("30000.00"),
                "ACTIVE", organizationId, departmentId, branchId, managerId, false, now, now
        );
        return employeeId;
    }

    private UUID insertShift(UUID organizationId) {
        UUID shiftId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        jdbcTemplate.update(
                """
                insert into shifts
                    (id, organization_id, name, start_time, end_time, break_minutes, active, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                shiftId, organizationId, "Tenant Test Shift", LocalTime.of(9, 0),
                LocalTime.of(17, 0), 30, true, now, now
        );
        return shiftId;
    }

    private UUID insertAttendance(UUID employeeId) {
        UUID attendanceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        jdbcTemplate.update(
                """
                insert into attendances
                    (id, employee_id, work_date, check_in, working_minutes, overtime_minutes,
                     status, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                attendanceId, employeeId, LocalDate.now(), now, 420, 0, "PRESENT", now, now
        );
        return attendanceId;
    }

    private UUID insertLeaveRequest(UUID employeeId) {
        UUID leaveRequestId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        jdbcTemplate.update(
                """
                insert into leave_requests
                    (id, employee_id, leave_type, start_date, end_date, total_days,
                     status, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                leaveRequestId, employeeId, "ANNUAL", LocalDate.now().plusDays(10),
                LocalDate.now().plusDays(10), 1, "PENDING", now, now
        );
        return leaveRequestId;
    }
}
