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
}
