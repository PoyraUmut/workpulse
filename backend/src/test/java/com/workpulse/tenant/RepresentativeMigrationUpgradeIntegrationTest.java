package com.workpulse.tenant;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import com.zaxxer.hikari.HikariDataSource;
import org.postgresql.ds.PGSimpleDataSource;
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

    private String schemaName;

    @AfterEach
    void dropUpgradeSchema() {
        if (schemaName != null) {
            jdbcTemplate.execute("drop schema if exists " + schemaName + " cascade");
        }
    }

    @Test
    void shouldUpgradeRepresentativeLegacyOrganizationAndEmployeeDataFromV40ToV49() {
        schemaName = "wp_upgrade_" + UUID.randomUUID().toString().replace("-", "");
        jdbcTemplate.execute("create schema " + schemaName);

        Flyway legacyFlyway = Flyway.configure()
                .dataSource(upgradeDataSource())
                .locations("classpath:db/migration")
                .schemas(schemaName)
                .defaultSchema(schemaName)
                .createSchemas(false)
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

        jdbcTemplate.update(
                "insert into " + schemaName + ".organizations (id, name, email, phone, timezone, currency, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                organizationId, "Legacy Upgrade Organization", organizationId + "@example.test",
                "+900000000000", "Europe/Istanbul", "TRY", "ACTIVE", now, now
        );
        jdbcTemplate.update(
                "insert into " + schemaName + ".branches (id, organization_id, name, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?)",
                branchId, organizationId, "Legacy Branch", "ACTIVE", now, now
        );
        jdbcTemplate.update(
                "insert into " + schemaName + ".departments (id, organization_id, name, status, created_at, updated_at) values (?, ?, ?, ?, ?, ?)",
                departmentId, organizationId, "Legacy Department", "ACTIVE", now, now
        );
        insertEmployee(activeEmployeeId, organizationId, branchId, departmentId, activeHireDate, "ACTIVE", now);
        insertEmployee(inactiveEmployeeId, organizationId, branchId, departmentId, inactiveHireDate, "INACTIVE", now);
        jdbcTemplate.update(
                "insert into " + schemaName + ".users (id, organization_id, employee_id, email, password, role, enabled, is_organization_owner, token_version, mfa_enabled, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                userId, organizationId, activeEmployeeId, "legacy-user-" + userId + "@example.test",
                "not-a-real-login-hash", "EMPLOYEE", true, false, 0, false, now, now
        );

        Flyway currentFlyway = Flyway.configure()
                .dataSource(upgradeDataSource())
                .locations("classpath:db/migration")
                .schemas(schemaName)
                .defaultSchema(schemaName)
                .createSchemas(false)
                .load();
        currentFlyway.migrate();

        String latestVersion = jdbcTemplate.queryForObject(
                "select version from " + schemaName + ".flyway_schema_history where success = true order by installed_rank desc limit 1",
                String.class
        );
        assertThat(latestVersion).isEqualTo("49");

        Integer employeeCount = jdbcTemplate.queryForObject(
                "select count(*) from " + schemaName + ".employees where organization_id = ?",
                Integer.class,
                organizationId
        );
        assertThat(employeeCount).isEqualTo(2);

        Integer activeEmploymentPeriod = jdbcTemplate.queryForObject(
                "select count(*) from " + schemaName + ".employee_employment_periods where employee_id = ? and start_date = ? and end_date is null and end_date_estimated = false and is_current = true",
                Integer.class,
                activeEmployeeId,
                activeHireDate
        );
        assertThat(activeEmploymentPeriod).isEqualTo(1);

        Integer inactiveEmploymentPeriod = jdbcTemplate.queryForObject(
                "select count(*) from " + schemaName + ".employee_employment_periods where employee_id = ? and start_date = ? and end_date is null and end_date_estimated = true and is_current = false and termination_reason is not null",
                Integer.class,
                inactiveEmployeeId,
                inactiveHireDate
        );
        assertThat(inactiveEmploymentPeriod).isEqualTo(1);

        Integer legacyAssignmentSnapshot = jdbcTemplate.queryForObject(
                "select count(*) from " + schemaName + ".employee_assignment_history where employee_id = ? and branch_id = ? and department_id = ? and is_current = true and legacy_snapshot = true",
                Integer.class,
                activeEmployeeId,
                branchId,
                departmentId
        );
        assertThat(legacyAssignmentSnapshot).isEqualTo(1);

        Integer inactiveAssignmentCount = jdbcTemplate.queryForObject(
                "select count(*) from " + schemaName + ".employee_assignment_history where employee_id = ?",
                Integer.class,
                inactiveEmployeeId
        );
        assertThat(inactiveAssignmentCount).isZero();

        Integer ownerNameColumn = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.columns where table_schema = ? and table_name = 'users' and column_name = 'full_name'",
                Integer.class,
                schemaName
        );
        assertThat(ownerNameColumn).isEqualTo(1);

        Integer fullNameBeforeBackfill = jdbcTemplate.queryForObject(
                "select count(*) from " + schemaName + ".users where id = ? and full_name is null",
                Integer.class,
                userId
        );
        assertThat(fullNameBeforeBackfill).isEqualTo(1);

        jdbcTemplate.update(
                "update " + schemaName + ".users set full_name = ? where id = ?",
                "Legacy Employee User",
                userId
        );
        String persistedFullName = jdbcTemplate.queryForObject(
                "select full_name from " + schemaName + ".users where id = ?",
                String.class,
                userId
        );
        assertThat(persistedFullName).isEqualTo("Legacy Employee User");

        Integer tenantConstraints = jdbcTemplate.queryForObject(
                "select count(*) from pg_catalog.pg_constraint where connamespace = ?::regnamespace and conname in ('fk_employees_department_org', 'fk_employees_branch_org', 'fk_employee_employment_period_employee_org', 'fk_employee_assignment_history_employee_org')",
                Integer.class,
                schemaName
        );
        assertThat(tenantConstraints).isEqualTo(4);
    }

    private DataSource upgradeDataSource() {
        HikariDataSource hikariDataSource = (HikariDataSource) dataSource;
        PGSimpleDataSource isolatedDataSource = new PGSimpleDataSource();
        isolatedDataSource.setURL(hikariDataSource.getJdbcUrl());
        isolatedDataSource.setUser(hikariDataSource.getUsername());
        isolatedDataSource.setPassword(hikariDataSource.getPassword());
        isolatedDataSource.setCurrentSchema(schemaName);
        return isolatedDataSource;
    }

    private void insertEmployee(
            UUID employeeId,
            UUID organizationId,
            UUID branchId,
            UUID departmentId,
            LocalDate hireDate,
            String status,
            LocalDateTime now
    ) {
        jdbcTemplate.update(
                "insert into " + schemaName + ".employees (id, organization_id, department_id, branch_id, manager_id, first_name, last_name, email, phone, job_title, hire_date, salary, status, is_owner, is_manager, created_at, updated_at) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                employeeId, organizationId, departmentId, branchId, null, "Legacy", status.equals("ACTIVE") ? "Active" : "Inactive",
                employeeId + "@example.test", "+900000000001", "Employee", hireDate,
                new BigDecimal("30000.00"), status, false, false, now, now
        );
    }
}
