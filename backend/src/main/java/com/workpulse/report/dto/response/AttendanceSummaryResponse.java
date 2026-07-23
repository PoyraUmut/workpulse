package com.workpulse.report.dto.response;

import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record AttendanceSummaryResponse(

        long todayPresentEmployees,

        long todayAbsentEmployees,

        BigDecimal attendanceRate

) {
}