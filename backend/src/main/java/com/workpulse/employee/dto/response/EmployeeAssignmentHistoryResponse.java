package com.workpulse.employee.dto.response;

import java.time.LocalDate;
import java.util.UUID;

public record EmployeeAssignmentHistoryResponse(
        UUID id,
        UUID branchId,
        String branchName,
        UUID departmentId,
        String departmentName,
        UUID managerId,
        String managerName,
        LocalDate effectiveFrom,
        LocalDate effectiveTo,
        Boolean current,
        Boolean legacySnapshot
) {
}
