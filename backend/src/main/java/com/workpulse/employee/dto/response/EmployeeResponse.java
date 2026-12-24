package com.workpulse.employee.dto.response;

import com.workpulse.employee.enums.EmployeeStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record EmployeeResponse(

        UUID id,

        String firstName,

        String lastName,

        String email,

        String phone,

        String jobTitle,

        LocalDate hireDate,

        BigDecimal salary,

        EmployeeStatus status,

        UUID organizationId,

        UUID departmentId,

        UUID branchId,

        UUID managerId,

        Boolean isManager,

        LocalDateTime createdAt,

        LocalDateTime updatedAt

) {
}