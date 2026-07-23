package com.workpulse.report.dto.response;

public record EmployeeSummaryResponse(

        long totalEmployees,
        long activeEmployees,
        long onLeaveEmployees,
        long inactiveEmployees,
        long hiredThisMonth

) {
}