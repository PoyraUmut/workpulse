package com.workpulse.tenant;

import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.postgresql.ds.PGSimpleDataSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("dev")
class RepresentativeMigrationUpgradeIntegrationTest {

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String databaseName;

    @AfterEach
    void dropUpgradeDatabase() {
        if (databaseName != null) {
            jdbcTemplate.query(
                    "select pg_terminate_backend(pid) from pg_stat_activity where datname = ? and pid <> pg_backend_pid()",
                    (resultSet, rowNumber) -> resultSet.getBoolean(1),
                    databaseName
            );
            jdbcTemplate.execute("drop database if exists " + databaseName);
        }
    }

    @Test
    void shouldUpgradeRepresentativeLegacyOrganizationAndEmployeeDataFromV40ToV51() {
        databaseName = "wp_upgrade_" + UUID.randomUUID().toString().replace("-", "");
        jdbcTemplate.execute("create database " + databaseName);
        DataSource upgradeDataSource = upgradeDataSource();
        JdbcTemplate upgradeJdbcTemplate = new JdbcTemplate(upgradeDataSource);

        Flyway legacyFlyway = Flyway.configure()
                .dataSource(upgradeDataSource)
                .locations("classpath:db/migration")
                .schemas("public")
                .defaultSchema("public")
                .target(MigrationVersion.fromVersion("40"))
                .load();
        legacyFlyway.migrate();

        UUID organizationId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID departmentId = UUID.randomUUID();
        UUID activeEmployeeId = UUID.randomUUID();
        UUID inactiveEmployeeId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDate activeHireDate = LocalDate.now().minusYears(2);
        LocalDate inactiveHireDate = LocalDate.now().minusYears(5);
        LocalDateTime now = LocalDateTime.now();

        upgradeJdbcTemplate.update(
                "insert into organizations (id, name, email, phone, timezone, currency, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                organizationId, "Legacy Upgrade Organization", organizationId + "@example.test",
                "+900000000000", "Europe/Istanbul", "TRY", "ACTIVE", now, now
        );
        upgradeJdbcTemplate.update(
                "insert into organization_settings (id, organization_id, working_hours_start, working_hours_end, annual_leave_days, probation_period_months, payroll_day, carry_over_leave, max_carry_over_days, automatic_payroll, company_language, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                UUID.randomUUID(), organizationId, java.time.LocalTime.of(9, 0), java.time.LocalTime.of(18, 0),
                14, 2, 1, false, 0, false, "tr", now, now
        );
        upgradeJdbcTemplate.update(
                "insert into branches (id, organization_id, name, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?)",
                branchId, organizationId, "Legacy Branch", "ACTIVE", now, now
        );
        upgradeJdbcTemplate.update(
                "insert into departments (id, organization_id, name, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?)",
                departmentId, organizationId, "Legacy Department", "ACTIVE", now, now
        );
        insertEmployee(upgradeJdbcTemplate, activeEmployeeId, organizationId, branchId, departmentId, activeHireDate, "ACTIVE", now);
        insertEmployee(upgradeJdbcTemplate, inactiveEmployeeId, organizationId, branchId, departmentId, inactiveHireDate, "INACTIVE", now);
        upgradeJdbcTemplate.update(
                "insert into users (id, organization_id, employee_id, email, password, role, enabled, is_organization_owner, token_version, mfa_enabled, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                userId, organizationId, activeEmployeeId, "legacy-user-" + userId + "@example.test",
                "not-a-real-login-hash", "EMPLOYEE", true, false, 0, false, now, now
        );

        UUID shiftId = UUID.randomUUID();
        UUID shiftAssignmentId = UUID.randomUUID();
        UUID attendanceId = UUID.randomUUID();
        UUID leaveRequestId = UUID.randomUUID();
        UUID payrollId = UUID.randomUUID();
        UUID payrollPeriodId = UUID.randomUUID();
        UUID documentId = UUID.randomUUID();
        LocalDate workDate = LocalDate.now().minusDays(3);
        LocalDateTime scheduledStart = workDate.atTime(9, 0);
        LocalDateTime scheduledEnd = workDate.atTime(18, 0);

        upgradeJdbcTemplate.update(
                "insert into shifts (id, organization_id, name, description, start_time, end_time, break_minutes, active, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                shiftId, organizationId, "Legacy Day Shift", "Existing shift before upgrade",
                java.time.LocalTime.of(9, 0), java.time.LocalTime.of(18, 0), 60, true, now, now
        );
        upgradeJdbcTemplate.update(
                "insert into shift_assignments (id, employee_id, shift_id, organization_id, start_at, end_at, active, created_at, updated_at, break_minutes) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                shiftAssignmentId, activeEmployeeId, shiftId, organizationId,
                scheduledStart, scheduledEnd, true, now, now, 60
        );
        upgradeJdbcTemplate.update(
                "insert into attendances (id, employee_id, work_date, check_in, check_out, working_minutes, overtime_minutes, status, notes, created_at, updated_at, scheduled_start_at, scheduled_end_at, late_minutes, scheduled_break_minutes, actual_break_minutes, early_departure_minutes, overtime_approval_status) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                attendanceId, activeEmployeeId, workDate, scheduledStart.plusMinutes(5),
                scheduledEnd, 475, 0, "PRESENT", "Legacy attendance record",
                now, now, scheduledStart, scheduledEnd, 5, 60, 60, 0, "NOT_APPLICABLE"
        );
        upgradeJdbcTemplate.update(
                "insert into leave_requests (id, employee_id, leave_type, start_date, end_date, total_days, status, reason, approved_by, approved_at, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                leaveRequestId, activeEmployeeId, "ANNUAL", workDate.plusDays(7),
                workDate.plusDays(8), 2, "APPROVED", "Legacy approved annual leave",
                inactiveEmployeeId, now, now, now
        );
        upgradeJdbcTemplate.update(
                "insert into payrolls (id, employee_id, base_salary, bonus, deduction, gross_salary, net_salary, overtime_payment, payment_date, payroll_period, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                payrollId, activeEmployeeId, new BigDecimal("30000.00"),
                new BigDecimal("1000.00"), new BigDecimal("250.00"),
                new BigDecimal("31000.00"), new BigDecimal("30750.00"),
                new BigDecimal("0.00"), workDate.plusDays(10),
                workDate.withDayOfMonth(1), "PAID", now, now
        );
        upgradeJdbcTemplate.update(
                "insert into payroll_periods (id, organization_id, period_year, period_month, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?)",
                payrollPeriodId, organizationId, workDate.getYear(), workDate.getMonthValue(),
                "OPEN", now, now
        );
        upgradeJdbcTemplate.update(
                "insert into documents (id, employee_id, organization_id, category, file_name, file_type, storage_path, stored_file_name, file_size, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                documentId, activeEmployeeId, organizationId, "CONTRACT",
                "legacy-contract.pdf", "application/pdf",
                "legacy/organization/" + organizationId + "/legacy-contract.pdf",
                "legacy-contract-" + documentId + ".pdf", 4096L, now, now
        );

        Flyway currentFlyway = Flyway.configure()
                .dataSource(upgradeDataSource)
                .locations("classpath:db/migration")
                .schemas("public")
                .defaultSchema("public")
                .load();
        currentFlyway.migrate();

        String latestVersion = upgradeJdbcTemplate.queryForObject(
                "select version from flyway_schema_history where success = true order by installed_rank desc limit 1",
                String.class
        );
        assertThat(latestVersion).isEqualTo("51");

        Integer employeeCount = upgradeJdbcTemplate.queryForObject(
                "select count(*) from employees where organization_id = ?",
                Integer.class,
                organizationId
        );
        assertThat(employeeCount).isEqualTo(2);

        Integer legacyWorkModeCount = upgradeJdbcTemplate.queryForObject(
                "select count(*) from employees where organization_id = ? and work_mode = 'SHIFT'",
                Integer.class,
                organizationId
        );
        assertThat(legacyWorkModeCount).isEqualTo(2);

        String defaultWorkingDays = upgradeJdbcTemplate.queryForObject(
                "select working_days from organization_settings where organization_id = ?",
                String.class,
                organizationId
        );
        assertThat(defaultWorkingDays).isEqualTo("MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY");

        Integer activeEmploymentPeriod = upgradeJdbcTemplate.queryForObject(
                "select count(*) from employee_employment_periods where employee_id = ? and start_date = ? and end_date is null and end_date_estimated = false and is_current = true",
                Integer.class,
                activeEmployeeId,
                activeHireDate
        );
        assertThat(activeEmploymentPeriod).isEqualTo(1);

        Integer inactiveEmploymentPeriod = upgradeJdbcTemplate.queryForObject(
                "select count(*) from employee_employment_periods where employee_id = ? and start_date = ? and end_date is null and end_date_estimated = true and is_current = false and termination_reason is not null",
                Integer.class,
                inactiveEmployeeId,
                inactiveHireDate
        );
        assertThat(inactiveEmploymentPeriod).isEqualTo(1);

        Integer legacyAssignmentSnapshot = upgradeJdbcTemplate.queryForObject(
                "select count(*) from employee_assignment_history where employee_id = ? and branch_id = ? and department_id = ? and is_current = true and legacy_snapshot = true",
                Integer.class,
                activeEmployeeId,
                branchId,
                departmentId
        );
        assertThat(legacyAssignmentSnapshot).isEqualTo(1);

        Integer inactiveAssignmentCount = upgradeJdbcTemplate.queryForObject(
                "select count(*) from employee_assignment_history where employee_id = ?",
                Integer.class,
                inactiveEmployeeId
        );
        assertThat(inactiveAssignmentCount).isZero();

        Integer ownerNameColumn = upgradeJdbcTemplate.queryForObject(
                "select count(*) from information_schema.columns where table_schema = 'public' and table_name = 'users' and column_name = 'full_name'",
                Integer.class
        );
        assertThat(ownerNameColumn).isEqualTo(1);

        Integer fullNameBeforeBackfill = upgradeJdbcTemplate.queryForObject(
                "select count(*) from users where id = ? and full_name is null",
                Integer.class,
                userId
        );
        assertThat(fullNameBeforeBackfill).isEqualTo(1);

        upgradeJdbcTemplate.update(
                "update users set full_name = ? where id = ?",
                "Legacy Employee User",
                userId
        );
        String persistedFullName = upgradeJdbcTemplate.queryForObject(
                "select full_name from users where id = ?",
                String.class,
                userId
        );
        assertThat(persistedFullName).isEqualTo("Legacy Employee User");

        assertThat(upgradeJdbcTemplate.queryForObject(
                "select count(*) from shifts where id = ? and organization_id = ? and name = ? and break_minutes = ?",
                Integer.class, shiftId, organizationId, "Legacy Day Shift", 60
        )).isEqualTo(1);

        assertThat(upgradeJdbcTemplate.queryForObject(
                "select count(*) from shift_assignments where id = ? and employee_id = ? and shift_id = ? and organization_id = ? and start_at = ? and end_at = ? and break_minutes = ?",
                Integer.class, shiftAssignmentId, activeEmployeeId, shiftId, organizationId,
                scheduledStart, scheduledEnd, 60
        )).isEqualTo(1);

        assertThat(upgradeJdbcTemplate.queryForObject(
                "select count(*) from attendances where id = ? and employee_id = ? and work_date = ? and working_minutes = ? and scheduled_start_at = ? and scheduled_end_at = ? and actual_break_minutes = ? and overtime_approval_status = ?",
                Integer.class, attendanceId, activeEmployeeId, workDate, 475,
                scheduledStart, scheduledEnd, 60, "NOT_APPLICABLE"
        )).isEqualTo(1);

        assertThat(upgradeJdbcTemplate.queryForObject(
                "select count(*) from leave_requests where id = ? and employee_id = ? and leave_type = ? and status = ? and total_days = ? and approved_by = ?",
                Integer.class, leaveRequestId, activeEmployeeId, "ANNUAL", "APPROVED", 2, inactiveEmployeeId
        )).isEqualTo(1);

        assertThat(upgradeJdbcTemplate.queryForObject(
                "select count(*) from payrolls where id = ? and employee_id = ? and payroll_period = ? and status = ? and base_salary = ? and gross_salary = ? and net_salary = ?",
                Integer.class, payrollId, activeEmployeeId, workDate.withDayOfMonth(1),
                "PAID", new BigDecimal("30000.00"), new BigDecimal("31000.00"),
                new BigDecimal("30750.00")
        )).isEqualTo(1);

        assertThat(upgradeJdbcTemplate.queryForObject(
                "select count(*) from payroll_periods where organization_id = ? and period_year = ? and period_month = ? and status = 'OPEN'",
                Integer.class, organizationId, workDate.getYear(), workDate.getMonthValue()
        )).isEqualTo(1);

        assertThat(upgradeJdbcTemplate.queryForObject(
                "select count(*) from documents where id = ? and employee_id = ? and organization_id = ? and file_name = ? and storage_path = ? and stored_file_name = ? and file_size = ?",
                Integer.class, documentId, activeEmployeeId, organizationId,
                "legacy-contract.pdf",
                "legacy/organization/" + organizationId + "/legacy-contract.pdf",
                "legacy-contract-" + documentId + ".pdf", 4096L
        )).isEqualTo(1);

        Integer newTenantConstraints = upgradeJdbcTemplate.queryForObject(
                "select count(*) from pg_catalog.pg_constraint where connamespace = 'public'::regnamespace and conname in ('fk_salary_history_employee_org', 'fk_employee_payroll_profile_employee_org', 'fk_payroll_adjustment_employee_org', 'fk_payroll_adjustment_original_payroll_employee', 'fk_payroll_adjustment_applied_payroll_employee', 'fk_shift_assignment_employee_org', 'fk_shift_assignment_shift_org', 'fk_attendance_correction_employee_org', 'fk_attendance_correction_attendance_employee', 'fk_leave_balance_employee_org', 'fk_leave_balance_request_employee', 'fk_documents_employee_org', 'fk_invitation_employee_org')",
                Integer.class
        );
        assertThat(newTenantConstraints).isEqualTo(13);

        Integer tenantConstraints = upgradeJdbcTemplate.queryForObject(
                "select count(*) from pg_catalog.pg_constraint where connamespace = 'public'::regnamespace and conname in ('fk_employees_department_org', 'fk_employees_branch_org', 'fk_employee_employment_period_employee_org', 'fk_employee_assignment_history_employee_org')",
                Integer.class
        );
        assertThat(tenantConstraints).isEqualTo(4);
    }

    private DataSource upgradeDataSource() {
        HikariDataSource hikariDataSource = (HikariDataSource) dataSource;
        String jdbcUrl = hikariDataSource.getJdbcUrl();
        int queryIndex = jdbcUrl.indexOf('?');
        String baseUrl = queryIndex < 0 ? jdbcUrl : jdbcUrl.substring(0, queryIndex);
        String query = queryIndex < 0 ? "" : jdbcUrl.substring(queryIndex);
        int databaseSeparator = baseUrl.lastIndexOf('/');
        String upgradeUrl = baseUrl.substring(0, databaseSeparator + 1) + databaseName + query;

        PGSimpleDataSource isolatedDataSource = new PGSimpleDataSource();
        isolatedDataSource.setURL(upgradeUrl);
        isolatedDataSource.setUser(hikariDataSource.getUsername());
        isolatedDataSource.setPassword(hikariDataSource.getPassword());
        return isolatedDataSource;
    }

    private void insertEmployee(
            JdbcTemplate target,
            UUID employeeId,
            UUID organizationId,
            UUID branchId,
            UUID departmentId,
            LocalDate hireDate,
            String status,
            LocalDateTime now
    ) {
        target.update(
                "insert into employees (id, organization_id, department_id, branch_id, manager_id, first_name, last_name, email, phone, job_title, hire_date, salary, status, is_owner, is_manager, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                employeeId, organizationId, departmentId, branchId, null, "Legacy", status.equals("ACTIVE") ? "Active" : "Inactive",
                employeeId + "@example.test", "+900000000001", "Employee", hireDate,
                new BigDecimal("30000.00"), status, false, false, now, now
        );
    }
}
