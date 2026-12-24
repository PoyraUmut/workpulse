package com.workpulse.payroll.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
public class CreatePayrollRequest {

    @NotNull(message = "Employee id is required.")
    private UUID employeeId;

    @NotNull(message = "Payroll period is required.")
    private LocalDate payrollPeriod;

    @NotNull(message = "Base salary is required.")
    @DecimalMin(value = "0.00", message = "Base salary must be greater than or equal to 0.")
    private BigDecimal baseSalary;

    @NotNull(message = "Overtime payment is required.")
    @DecimalMin(value = "0.00", message = "Overtime payment must be greater than or equal to 0.")
    private BigDecimal overtimePayment;

    @NotNull(message = "Bonus is required.")
    @DecimalMin(value = "0.00", message = "Bonus must be greater than or equal to 0.")
    private BigDecimal bonus;

    @NotNull(message = "Deduction is required.")
    @DecimalMin(value = "0.00", message = "Deduction must be greater than or equal to 0.")
    private BigDecimal deduction;

}