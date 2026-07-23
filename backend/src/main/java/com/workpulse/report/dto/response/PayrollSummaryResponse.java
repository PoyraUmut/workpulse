package com.workpulse.report.dto.response;

import java.math.BigDecimal;

public record PayrollSummaryResponse(

        long totalPayrolls,

        BigDecimal totalNetSalary,

        BigDecimal averageNetSalary,

        BigDecimal highestNetSalary,

        BigDecimal lowestNetSalary

) {
}