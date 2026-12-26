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
    void shouldUpgradeRepresentativeLegacyOrganizationAndEmployeeDataFromV40ToV49() {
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
        assertThat(latestVersion).isEqualTo("49");

        Integer employeeCount = upgradeJdbcTemplate.queryForObject(
                "select count(*) from employees where organization_id = ?",
                Integer.class,
                organizationId
        );
        assertThat(employeeCount).isEqualTo(2);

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
