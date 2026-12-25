package com.workpulse.payroll.entity;

import com.workpulse.common.entity.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "payroll_statutory_snapshots", uniqueConstraints = {
        @UniqueConstraint(name = "uk_payroll_statutory_snapshot", columnNames = {"payroll_id"})
})
@Getter
@Setter
@NoArgsConstructor
public class PayrollStatutorySnapshot extends AuditableEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payroll_id", nullable = false)
    private Payroll payroll;

    @Column(name = "legal_parameter_id")
    private UUID legalParameterId;

    @Column(name = "insurance_type", nullable = false, length = 40)
    private String insuranceType;

    @Column(name = "employer_incentive", nullable = false, length = 40)
    private String employerIncentive;

    @Column(name = "meal_payment_type", nullable = false, length = 30)
    private String mealPaymentType;

    @Column(name = "transport_payment_type", nullable = false, length = 40)
    private String transportPaymentType;

    @Column(name = "minimum_wage_exemption_enabled", nullable = false)
    private Boolean minimumWageExemptionEnabled;

    @Column(name = "previous_employer_tax_year")
    private Integer previousEmployerTaxYear;

    @Column(name = "previous_employer_cumulative_tax_base", nullable = false, precision = 14, scale = 2)
    private BigDecimal previousEmployerCumulativeTaxBase;

    @Column(name = "previous_employer_tax_withheld_before_exemption", nullable = false, precision = 14, scale = 2)
    private BigDecimal previousEmployerTaxWithheldBeforeExemption;

    @Column(name = "tax_year", nullable = false)
    private Integer taxYear;

    @Column(name = "worked_days", nullable = false)
    private Integer workedDays;

    @Column(name = "meal_eligible_days", nullable = false)
    private Integer mealEligibleDays;

    @Column(name = "meal_eligible_days_before_change", nullable = false)
    private Integer mealEligibleDaysBeforeChange;

    @Column(name = "meal_eligible_days_after_change", nullable = false)
    private Integer mealEligibleDaysAfterChange;

    @Column(name = "transport_eligible_days", nullable = false)
    private Integer transportEligibleDays;


    @Column(name = "gross_earnings", nullable = false, precision = 14, scale = 2)
    private BigDecimal grossEarnings;

    @Column(name = "non_cash_benefits", nullable = false, precision = 14, scale = 2)
    private BigDecimal nonCashBenefits;

    @Column(name = "sgk_base", nullable = false, precision = 14, scale = 2)
    private BigDecimal sgkBase;

    @Column(name = "employee_sgk", nullable = false, precision = 14, scale = 2)
    private BigDecimal employeeSgk;

    @Column(name = "employee_unemployment", nullable = false, precision = 14, scale = 2)
    private BigDecimal employeeUnemployment;

    @Column(name = "income_tax_base", nullable = false, precision = 14, scale = 2)
    private BigDecimal incomeTaxBase;

    @Column(name = "cumulative_income_tax_base", nullable = false, precision = 14, scale = 2)
    private BigDecimal cumulativeIncomeTaxBase;

    @Column(name = "income_tax_before_exemption", nullable = false, precision = 14, scale = 2)
    private BigDecimal incomeTaxBeforeExemption;

    @Column(name = "minimum_wage_income_tax_exemption", nullable = false, precision = 14, scale = 2)
    private BigDecimal minimumWageIncomeTaxExemption;

    @Column(name = "minimum_wage_income_tax_base", nullable = false, precision = 14, scale = 2)
    private BigDecimal minimumWageIncomeTaxBase;

    @Column(name = "income_tax", nullable = false, precision = 14, scale = 2)
    private BigDecimal incomeTax;

    @Column(name = "stamp_tax_before_exemption", nullable = false, precision = 14, scale = 2)
    private BigDecimal stampTaxBeforeExemption;

    @Column(name = "minimum_wage_stamp_tax_exemption", nullable = false, precision = 14, scale = 2)
    private BigDecimal minimumWageStampTaxExemption;

    @Column(name = "stamp_tax", nullable = false, precision = 14, scale = 2)
    private BigDecimal stampTax;

    @Column(name = "employer_sgk", nullable = false, precision = 14, scale = 2)
    private BigDecimal employerSgk;

    @Column(name = "employer_unemployment", nullable = false, precision = 14, scale = 2)
    private BigDecimal employerUnemployment;

    @Column(name = "employer_incentive_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal employerIncentiveAmount;

    @Column(name = "employer_total_cost", nullable = false, precision = 14, scale = 2)
    private BigDecimal employerTotalCost;

    @Column(name = "calculated_at", nullable = false)
    private LocalDateTime calculatedAt;
}
