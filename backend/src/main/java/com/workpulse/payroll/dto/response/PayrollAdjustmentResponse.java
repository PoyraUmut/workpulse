package com.workpulse.payroll.dto.response;

import com.workpulse.payroll.enums.PayrollAdjustmentStatus;
import com.workpulse.payroll.enums.PayrollAdjustmentType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record PayrollAdjustmentResponse(
        UUID id,
        UUID originalPayrollId,
        UUID employeeId,
        LocalDate adjustmentPeriod,
        PayrollAdjustmentType type,
        BigDecimal amount,
        String reason,
        PayrollAdjustmentStatus status,
        LocalDateTime createdAt,
        LocalDateTime decidedAt,
        UUID appliedPayrollId
) {
}
