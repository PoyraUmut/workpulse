package com.workpulse.dashboard.dto;

public record DashboardResponse(

        long totalOrganizations,

        long totalDepartments,

        long totalEmployees,

        long pendingLeaves,

        long approvedLeaves,

        long rejectedLeaves,

        long todayAttendances,

        long absentEmployees

) {
}