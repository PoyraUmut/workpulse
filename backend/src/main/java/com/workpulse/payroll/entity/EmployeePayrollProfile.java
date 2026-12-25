package com.workpulse.payroll.entity;

import com.workpulse.common.entity.AuditableEntity;
import com.workpulse.employee.entity.Employee;
import com.workpulse.organization.entity.Organization;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "employee_payroll_profiles", uniqueConstraints = {
        @UniqueConstraint(name = "uk_employee_payroll_profile", columnNames = {"employee_id"})
})
@Getter
@Setter
@NoArgsConstructor
public class EmployeePayrollProfile extends AuditableEntity {

    public enum InsuranceType {
        STANDARD_4A,
        SOCIAL_SECURITY_SUPPORT
    }

    public enum EmployerIncentive {
        NONE,
        TWO_POINT,
        FIVE_POINT_MANUFACTURING
    }

    public enum MealPaymentType {
        CASH,
        MEAL_CARD,
        ON_PREMISES
    }

    public enum TransportPaymentType {
        CASH,
        PUBLIC_TRANSPORT_CARD,
        EMPLOYER_TRANSPORT
    }

    @ManyToOne(optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @ManyToOne(optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @Enumerated(EnumType.STRING)
    @Column(name = "insurance_type", nullable = false, length = 40)
    private InsuranceType insuranceType = InsuranceType.STANDARD_4A;

    @Enumerated(EnumType.STRING)
    @Column(name = "employer_incentive", nullable = false, length = 40)
    private EmployerIncentive employerIncentive = EmployerIncentive.NONE;

    @Enumerated(EnumType.STRING)
    @Column(name = "meal_payment_type", nullable = false, length = 30)
    private MealPaymentType mealPaymentType = MealPaymentType.CASH;

    @Enumerated(EnumType.STRING)
    @Column(name = "transport_payment_type", nullable = false, length = 40)
    private TransportPaymentType transportPaymentType = TransportPaymentType.CASH;

    @Column(name = "minimum_wage_exemption_enabled", nullable = false)
    private Boolean minimumWageExemptionEnabled = true;

    @Column(name = "worked_days", nullable = false)
    private Integer workedDays = 30;

    @Column(name = "previous_employer_cumulative_tax_base", nullable = false, precision = 14, scale = 2)
    private java.math.BigDecimal previousEmployerCumulativeTaxBase = java.math.BigDecimal.ZERO;

    @Column(name = "previous_employer_tax_withheld_before_exemption", nullable = false, precision = 14, scale = 2)
    private java.math.BigDecimal previousEmployerTaxWithheldBeforeExemption = java.math.BigDecimal.ZERO;

    @Column(name = "previous_employer_tax_year")
    private Integer previousEmployerTaxYear;
}
