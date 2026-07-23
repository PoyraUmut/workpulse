package com.workpulse.report.dto.response;

import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record DashboardReportResponse(

        Long totalEmployees,

        Long activeEmployees,

        Long onLeaveEmployees,

        Long inactiveEmployees,

        Long totalDepartments,

        Long pendingLeaves,

        Long approvedLeaves,

        Long rejectedLeaves,

        Long todayPresentEmployees,

        BigDecimal monthlyPayrollTotal

) {
}