package com.workpulse.report.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public record MonthlyWorkforcePlanResponse(
        YearMonth month,
        long expectedEmployeeDays,
        long presentEmployeeDays,
        long absentEmployeeDays,
        long leaveEmployeeDays,
        BigDecimal attendanceRate,
        BigDecimal plannedHours,
        BigDecimal actualHours,
        List<DailyWorkforcePlan> days
) {
    public record DailyWorkforcePlan(
            LocalDate date,
            long expectedEmployees,
            long presentEmployees,
            long absentEmployees,
            long employeesOnLeave,
            long staffingGap,
            BigDecimal plannedHours,
            BigDecimal actualHours
    ) {
    }
}
