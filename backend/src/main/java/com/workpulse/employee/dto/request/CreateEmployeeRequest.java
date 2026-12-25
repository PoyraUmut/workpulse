package com.workpulse.employee.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CreateEmployeeRequest(

        @NotBlank(message = "First name is required.")
        String firstName,

        @NotBlank(message = "Last name is required.")
        String lastName,

        @Email(message = "Email must be valid.")
        @NotBlank(message = "Email is required.")
        String email,

        @NotBlank(message = "Phone is required.")
        String phone,

        @NotBlank(message = "Job title is required.")
        String jobTitle,

        @NotNull(message = "Hire date is required.")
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