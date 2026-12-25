package com.workpulse.employee.dto.response;

import com.workpulse.employee.enums.EmployeeStatus;

import java.time.LocalDate;
import java.util.UUID;

public record ManagerTeamMemberResponse(
        UUID id,
        String firstName,
        String lastName,
        String email,
        String jobTitle,
        LocalDate hireDate,
        EmployeeStatus status,
        UUID departmentId,
        UUID branchId,
        UUID managerId
) {
}
