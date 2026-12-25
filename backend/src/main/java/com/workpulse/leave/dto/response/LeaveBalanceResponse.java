package com.workpulse.leave.dto.response;

import java.util.UUID;

public record LeaveBalanceResponse(
        UUID employeeId,
        String employeeName,
        Integer leaveYear,
        Integer entitlementDays,
        Integer carryOverDays,
        Integer adjustmentDays,
        Integer usedDays,
        Integer remainingDays
) {
}
