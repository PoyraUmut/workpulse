package com.workpulse.shift;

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
class ShiftAssignmentMigrationIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldInstallConstraintAndRejectConcurrentStyleOverlappingAssignments() {
        UUID organizationId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();
        UUID shiftId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        jdbcTemplate.update(
                """
                insert into organizations
                    (id, name, email, phone, timezone, currency, status, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                organizationId, "Overlap Test", organizationId + "@example.test",
                "5550000000", "Europe/Istanbul", "TRY", "ACTIVE", now, now
        );

        jdbcTemplate.update(
                """
                insert into departments (id, organization_id, name, status, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?)
                """,
                departmentId, organizationId, "Test", "ACTIVE", now, now
        );

        jdbcTemplate.update(
                """
                insert into branches
                    (id, organization_id, name, status, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?)
                """,
                branchId, organizationId, "Test Branch", "ACTIVE", now, now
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

        jdbcTemplate.update(
                """
                insert into shifts
                    (id, name, start_time, end_time, break_minutes, active, organization_id, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                shiftId, "Test Shift", LocalTime.of(9, 0), LocalTime.of(17, 0), 30,
                true, organizationId, now, now
        );

        insertAssignment(UUID.randomUUID(), employeeId, shiftId, organizationId,
                now.plusDays(1).withHour(9), now.plusDays(1).withHour(17), now);

        Integer constraintCount = jdbcTemplate.queryForObject(
                """
                select count(*)
                from pg_constraint
                where conname = 'ex_shift_assignment_no_active_overlap'
                  and contype = 'x'
                """,
                Integer.class
        );
        assertThat(constraintCount).isEqualTo(1);

        assertThatThrownBy(() -> insertAssignment(
                UUID.randomUUID(), employeeId, shiftId, organizationId,
                now.plusDays(1).withHour(16), now.plusDays(1).withHour(20), now
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldInstallApprovedOvertimeMinutesOnPayrolls() {
        Integer columnCount = jdbcTemplate.queryForObject(
                """
                select count(*)
                from information_schema.columns
                where table_schema = 'public'
                  and table_name = 'payrolls'
                  and column_name = 'approved_overtime_minutes'
                  and is_nullable = 'NO'
                """,
                Integer.class
        );

        assertThat(columnCount).isEqualTo(1);
    }

    private void insertAssignment(
            UUID assignmentId,
            UUID employeeId,
            UUID shiftId,
            UUID organizationId,
            LocalDateTime startAt,
            LocalDateTime endAt,
            LocalDateTime now
    ) {
        jdbcTemplate.update(
                """
                insert into shift_assignments
                    (id, employee_id, shift_id, organization_id, start_at, end_at, active, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                assignmentId, employeeId, shiftId, organizationId, startAt, endAt, true, now, now
        );
    }
}
