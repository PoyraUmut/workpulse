package com.workpulse.employee.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record RehireEmployeeRequest(

        @NotNull(message = "Rehire date is required.")
        LocalDate hireDate,

        @NotNull(message = "Salary is required.")
        @DecimalMin(value = "0.0", inclusive = false, message = "Salary must be greater than zero.")
        BigDecimal salary,

        @NotNull(message = "Department id is required.")
        UUID departmentId,

        @NotNull(message = "Branch id is required.")
        UUID branchId,

        UUID managerId,

        Boolean isManager

) {
}
