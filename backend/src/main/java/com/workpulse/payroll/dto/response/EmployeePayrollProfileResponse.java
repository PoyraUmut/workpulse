package com.workpulse.payroll.dto.response;

import com.workpulse.payroll.entity.EmployeePayrollProfile;

import java.math.BigDecimal;

public record EmployeePayrollProfileResponse(
        EmployeePayrollProfile.InsuranceType insuranceType,
        EmployeePayrollProfile.EmployerIncentive employerIncentive,
        EmployeePayrollProfile.MealPaymentType mealPaymentType,
        EmployeePayrollProfile.TransportPaymentType transportPaymentType,
        Integer workedDays,
        Boolean minimumWageExemptionEnabled,
        Integer previousEmployerTaxYear,
        BigDecimal previousEmployerCumulativeTaxBase,
        BigDecimal previousEmployerTaxWithheldBeforeExemption
) {
}
