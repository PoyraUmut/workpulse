package com.workpulse.payroll.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record EmployeeSalaryHistoryResponse(
        UUID id,
        UUID employeeId,
        LocalDate effectiveFrom,
        BigDecimal salary,
        String reason,
        LocalDateTime createdAt
) {
}
