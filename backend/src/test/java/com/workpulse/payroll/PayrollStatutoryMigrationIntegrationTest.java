package com.workpulse.payroll;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("dev")
@Transactional
class PayrollStatutoryMigrationIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldInstallEffectiveDated2026RulesAndProgressiveTaxBrackets() {
        Integer parameterCount = jdbcTemplate.queryForObject(
                "select count(*) from payroll_legal_parameters where tax_year = 2026 and effective_from = '2026-01-01'",
                Integer.class
        );
        Integer bracketCount = jdbcTemplate.queryForObject(
                "select count(*) from payroll_tax_brackets where tax_year = 2026",
                Integer.class
        );
        assertThat(parameterCount).isEqualTo(1);
        assertThat(bracketCount).isEqualTo(5);
    }

    @Test
    void shouldInstallEmployeePayrollProfilesAndImmutableCalculationSnapshots() {
        Integer profileTableCount = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.tables where table_schema = 'public' and table_name = 'employee_payroll_profiles'",
                Integer.class
        );
        Integer snapshotTableCount = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.tables where table_schema = 'public' and table_name = 'payroll_statutory_snapshots'",
                Integer.class
        );
        Integer incentiveColumnCount = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.columns where table_schema = 'public' and table_name = 'payroll_legal_parameters' and column_name = 'employer_two_point_incentive_rate'",
                Integer.class
        );
        Integer mealRuleCount = jdbcTemplate.queryForObject(
                "select count(*) from payroll_legal_parameters where tax_year = 2026 and meal_sgk_exemption_rate = 100.0000",
                Integer.class
        );
        Integer minimumWageBaseColumnCount = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.columns where table_schema = 'public' and table_name = 'payroll_statutory_snapshots' and column_name = 'minimum_wage_income_tax_base'",
                Integer.class
        );
        Integer mealEligibleDaysColumnCount = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.columns where table_schema = 'public' and table_name = 'payroll_statutory_snapshots' and column_name = 'meal_eligible_days'",
                Integer.class
        );
        BigDecimal employerSgkRate = jdbcTemplate.queryForObject(
                "select employer_sgk_rate from payroll_legal_parameters where tax_year = 2026 and effective_from = '2026-01-01'",
                BigDecimal.class
        );
        assertThat(profileTableCount).isEqualTo(1);
        assertThat(snapshotTableCount).isEqualTo(1);
        assertThat(incentiveColumnCount).isEqualTo(1);
        assertThat(minimumWageBaseColumnCount).isEqualTo(1);
        assertThat(mealEligibleDaysColumnCount).isEqualTo(1);
        assertThat(mealRuleCount).isEqualTo(1);
        assertThat(employerSgkRate).isEqualByComparingTo("21.7500");
    }

    @Test
    void shouldRejectPayrollProfileAssignedToDifferentOrganizationThanEmployee() {
        UUID organizationId = UUID.randomUUID();
        UUID otherOrganizationId = UUID.randomUUID();
        UUID employeeId = insertEmployee(organizationId, otherOrganizationId);

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                insert into employee_payroll_profiles
                    (id, employee_id, organization_id, created_at, updated_at)
                values (?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(), employeeId, otherOrganizationId, LocalDateTime.now(), LocalDateTime.now()
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldRejectSalaryHistoryAssignedToDifferentOrganizationThanEmployee() {
        UUID organizationId = UUID.randomUUID();
        UUID otherOrganizationId = UUID.randomUUID();
        UUID employeeId = insertEmployee(organizationId, otherOrganizationId);
        LocalDateTime now = LocalDateTime.now();

        assertThatThrownBy(() -> jdbcTemplate.update(
                """
                insert into employee_salary_history
                    (id, employee_id, organization_id, effective_from, salary, reason, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(), employeeId, otherOrganizationId, LocalDate.now(),
                new BigDecimal("30000.00"), "Tenant isolation test", now, now
        )).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void shouldInstallCompositePayrollTenantConstraints() {
        Integer constraintCount = jdbcTemplate.queryForObject(
                """
                select count(*)
                from pg_constraint
                where conname in (
                    'fk_salary_history_employee_org',
                    'fk_employee_payroll_profile_employee_org',
                    'fk_payroll_adjustment_employee_org',
                    'fk_payroll_adjustment_original_payroll_employee',
                    'fk_payroll_adjustment_applied_payroll_employee'
                )
                """,
                Integer.class
        );

        assertThat(constraintCount).isEqualTo(5);
    }

    private UUID insertEmployee(UUID organizationId, UUID otherOrganizationId) {
        UUID departmentId = UUID.randomUUID();
        UUID branchId = UUID.randomUUID();
        UUID employeeId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();

        jdbcTemplate.update(
                """
                insert into organizations
                    (id, name, email, phone, timezone, currency, status, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                organizationId, "Payroll Tenant Test", organizationId + "@example.test",
                "5550000000", "Europe/Istanbul", "TRY", "ACTIVE", now, now
        );
        jdbcTemplate.update(
                """
                insert into organizations
                    (id, name, email, phone, timezone, currency, status, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                otherOrganizationId, "Other Payroll Tenant", otherOrganizationId + "@example.test",
                "5550000001", "Europe/Istanbul", "TRY", "ACTIVE", now, now
        );
        jdbcTemplate.update(
                """
                insert into departments (id, organization_id, name, status, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?)
                """,
                departmentId, organizationId, "Payroll Test", "ACTIVE", now, now
        );
        jdbcTemplate.update(
                """
                insert into branches (id, organization_id, name, status, created_at, updated_at)
                values (?, ?, ?, ?, ?, ?)
                """,
                branchId, organizationId, "Payroll Test Branch", "ACTIVE", now, now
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

}
