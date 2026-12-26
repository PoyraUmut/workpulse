package com.workpulse.report.service;

import com.workpulse.report.dto.response.AttendanceSummaryResponse;
import com.workpulse.report.dto.response.MonthlyWorkforcePlanResponse;

import java.time.YearMonth;

public interface AttendanceReportService {

    AttendanceSummaryResponse getAttendanceSummary();

    MonthlyWorkforcePlanResponse getMonthlyWorkforcePlan(YearMonth month);

}