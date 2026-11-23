package com.workpulse.dashboard.dto;

import java.util.List;

public record DashboardResponse(

        long activeEmployees,

        long todayPresentEmployees,

        long pendingLeaveRequests,

        long todayAbsentEmployees,

        List<DashboardActivityResponse> recentActivities

) {
}
