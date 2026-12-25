package com.workpulse.payroll.dto.request;

import com.workpulse.payroll.entity.EmployeePayrollProfile;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record UpdateEmployeePayrollProfileRequest(
        @NotNull EmployeePayrollProfile.InsuranceType insuranceType,
        @NotNull EmployeePayrollProfile.EmployerIncentive employerIncentive,
        @NotNull EmployeePayrollProfile.MealPaymentType mealPaymentType,
        @NotNull EmployeePayrollProfile.TransportPaymentType transportPaymentType,
        @NotNull @Min(0) @Max(30) Integer workedDays,
        @NotNull Boolean minimumWageExemptionEnabled,
        @Min(2020) Integer previousEmployerTaxYear,
        @NotNull @DecimalMin("0.00") BigDecimal previousEmployerCumulativeTaxBase,
        @NotNull @DecimalMin("0.00") BigDecimal previousEmployerTaxWithheldBeforeExemption
) {
}
