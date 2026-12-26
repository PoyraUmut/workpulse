package com.workpulse.report.service;

import com.workpulse.report.dto.response.AttendanceSummaryResponse;
import com.workpulse.report.dto.response.MonthlyWorkforcePlanResponse;

import java.time.YearMonth;
import java.util.UUID;
import com.workpulse.employee.enums.EmployeeWorkMode;

public interface AttendanceReportService {

    AttendanceSummaryResponse getAttendanceSummary();

    MonthlyWorkforcePlanResponse getMonthlyWorkforcePlan(YearMonth month, UUID branchId, UUID departmentId, EmployeeWorkMode workMode, UUID employeeId);

}