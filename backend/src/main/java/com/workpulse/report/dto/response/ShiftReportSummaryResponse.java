package com.workpulse.report.dto.response;

public record ShiftReportSummaryResponse(
        long totalAssignments,
        long upcomingAssignments,
        long inProgressAssignments,
        long completedAssignments
) {
}
