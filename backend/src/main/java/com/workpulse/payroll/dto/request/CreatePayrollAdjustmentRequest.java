package com.workpulse.payroll.dto.request;

import com.workpulse.payroll.enums.PayrollAdjustmentType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreatePayrollAdjustmentRequest(
        @NotNull PayrollAdjustmentType type,
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal amount,
        @NotBlank String reason
) {
}
