package com.workpulse.report.dto.response;

import java.math.BigDecimal;

public record DepartmentSummaryResponse(

        long totalDepartments,

        long activeDepartments,

        long totalEmployees,

        BigDecimal averageEmployeesPerDepartment

) {
}