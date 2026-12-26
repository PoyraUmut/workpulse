package com.workpulse.report.service;

import com.workpulse.report.dto.response.AttendanceSummaryResponse;
import com.workpulse.report.dto.response.MonthlyWorkforcePlanResponse;

import java.time.YearMonth;
import java.util.UUID;

public interface AttendanceReportService {

    AttendanceSummaryResponse getAttendanceSummary();

    MonthlyWorkforcePlanResponse getMonthlyWorkforcePlan(YearMonth month, UUID branchId, UUID departmentId);

}