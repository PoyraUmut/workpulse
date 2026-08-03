package com.workpulse.organizationSettings.dto.response;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

public record OrganizationSettingsResponse(

        UUID id,

        UUID organizationId,

        LocalTime workingHoursStart,

        LocalTime workingHoursEnd,

        Integer annualLeaveDays,

        Integer probationPeriodMonths,

        Boolean carryOverLeave,

        Integer maxCarryOverDays,

        Integer payrollDay,

        Boolean automaticPayroll,

        String companyLanguage,

        LocalDateTime createdAt,

        LocalDateTime updatedAt

) {
}