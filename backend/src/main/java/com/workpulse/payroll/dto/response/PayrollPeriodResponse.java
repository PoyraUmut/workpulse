package com.workpulse.payroll.dto.response;

import com.workpulse.payroll.enums.PayrollPeriodStatus;

import java.time.LocalDateTime;

public record PayrollPeriodResponse(
        Integer year,
        Integer month,
        PayrollPeriodStatus status,
        long payrollCount,
        long paidCount,
        LocalDateTime closedAt
) {
}
