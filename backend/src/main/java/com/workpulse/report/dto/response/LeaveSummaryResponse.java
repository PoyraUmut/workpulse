package com.workpulse.report.dto.response;

public record LeaveSummaryResponse(

        long pendingLeaves,

        long approvedLeaves,

        long rejectedLeaves,

        long totalLeaves

) {
}