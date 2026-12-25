package com.workpulse.payroll.dto.response;

import java.math.BigDecimal;

public record PayrollStatutoryResponse(
        Integer workedDays,
        BigDecimal grossEarnings,
        BigDecimal nonCashBenefits,
        BigDecimal sgkBase,
        BigDecimal employeeSgk,
        BigDecimal employeeUnemployment,
        BigDecimal incomeTaxBase,
        BigDecimal cumulativeIncomeTaxBase,
        BigDecimal incomeTaxBeforeExemption,
        BigDecimal minimumWageIncomeTaxExemption,
        BigDecimal incomeTax,
        BigDecimal stampTaxBeforeExemption,
        BigDecimal minimumWageStampTaxExemption,
        BigDecimal stampTax,
        BigDecimal employerSgk,
        BigDecimal employerUnemployment,
        BigDecimal employerIncentiveAmount,
        BigDecimal employerTotalCost
) {
}
