package com.workpulse.payroll.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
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

    @Min(0)
    @Max(30)
    private Integer workedDays;

    @NotNull(message = "Payroll period is required.")
    private LocalDate payrollPeriod;

    @NotNull(message = "Base salary is required.")
    @DecimalMin(value = "0.00", message = "Base salary must be greater than or equal to 0.")
    @Digits(integer = 10, fraction = 2, message = "Base salary must have at most 2 decimal places.")
    private BigDecimal baseSalary;

    @NotNull(message = "Overtime payment is required.")
    @DecimalMin(value = "0.00", message = "Overtime payment must be greater than or equal to 0.")
    @Digits(integer = 10, fraction = 2, message = "Overtime payment must have at most 2 decimal places.")
    private BigDecimal overtimePayment;

    @NotNull(message = "Bonus is required.")
    @DecimalMin(value = "0.00", message = "Bonus must be greater than or equal to 0.")
    @Digits(integer = 10, fraction = 2, message = "Bonus must have at most 2 decimal places.")
    private BigDecimal bonus;

    @NotNull(message = "Meal allowance is required.")
    @DecimalMin(value = "0.00", message = "Meal allowance must be greater than or equal to 0.")
    @Digits(integer = 10, fraction = 2, message = "Meal allowance must have at most 2 decimal places.")
    private BigDecimal mealAllowance = BigDecimal.ZERO;

    @NotNull(message = "Transport allowance is required.")
    @DecimalMin(value = "0.00", message = "Transport allowance must be greater than or equal to 0.")
    @Digits(integer = 10, fraction = 2, message = "Transport allowance must have at most 2 decimal places.")
    private BigDecimal transportAllowance = BigDecimal.ZERO;

    @NotNull(message = "Deduction is required.")
    @DecimalMin(value = "0.00", message = "Deduction must be greater than or equal to 0.")
    @Digits(integer = 10, fraction = 2, message = "Deduction must have at most 2 decimal places.")
    private BigDecimal deduction;

}