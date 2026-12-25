package com.workpulse.payroll.entity;

import com.workpulse.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "payroll_legal_parameters", uniqueConstraints = {
        @UniqueConstraint(name = "uk_payroll_legal_parameter_year", columnNames = {"tax_year", "effective_from"})
}, indexes = {
        @Index(name = "idx_payroll_legal_parameter_effective", columnList = "effective_from,effective_to")
})
@Getter
@Setter
@NoArgsConstructor
public class PayrollLegalParameter extends BaseEntity {

    @Column(name = "tax_year", nullable = false)
    private Integer taxYear;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

    @Column(name = "minimum_wage_gross", nullable = false, precision = 12, scale = 2)
    private BigDecimal minimumWageGross;

    @Column(name = "sgk_daily_base_min", nullable = false, precision = 12, scale = 2)
    private BigDecimal sgkDailyBaseMin;

    @Column(name = "sgk_daily_base_max", nullable = false, precision = 12, scale = 2)
    private BigDecimal sgkDailyBaseMax;

    @Column(name = "employee_sgk_rate", nullable = false, precision = 7, scale = 4)
    private BigDecimal employeeSgkRate;

    @Column(name = "employee_unemployment_rate", nullable = false, precision = 7, scale = 4)
    private BigDecimal employeeUnemploymentRate;

    @Column(name = "employer_sgk_rate", nullable = false, precision = 7, scale = 4)
    private BigDecimal employerSgkRate;

    @Column(name = "employer_unemployment_rate", nullable = false, precision = 7, scale = 4)
    private BigDecimal employerUnemploymentRate;

    @Column(name = "stamp_tax_rate", nullable = false, precision = 9, scale = 6)
    private BigDecimal stampTaxRate;

    @Column(name = "meal_income_tax_exemption_daily", nullable = false, precision = 12, scale = 2)
    private BigDecimal mealIncomeTaxExemptionDaily;

    @Column(name = "transport_income_tax_exemption_daily", nullable = false, precision = 12, scale = 2)
    private BigDecimal transportIncomeTaxExemptionDaily;

    @Column(name = "meal_sgk_exemption_daily", nullable = false, precision = 12, scale = 2)
    private BigDecimal mealSgkExemptionDaily;

    @Column(name = "meal_sgk_exemption_rate", nullable = false, precision = 7, scale = 4)
    private BigDecimal mealSgkExemptionRate;

    @Column(name = "employer_sgk_incentive_rate", nullable = false, precision = 7, scale = 4)
    private BigDecimal employerSgkIncentiveRate;

    @Column(name = "employer_two_point_incentive_rate", nullable = false, precision = 7, scale = 4)
    private BigDecimal employerTwoPointIncentiveRate;

    @Column(name = "employer_manufacturing_incentive_rate", nullable = false, precision = 7, scale = 4)
    private BigDecimal employerManufacturingIncentiveRate;

    @Column(name = "support_employee_sgk_rate", nullable = false, precision = 7, scale = 4)
    private BigDecimal supportEmployeeSgkRate;

    @Column(name = "support_employer_sgk_rate", nullable = false, precision = 7, scale = 4)
    private BigDecimal supportEmployerSgkRate;
}
