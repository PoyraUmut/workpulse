package com.workpulse.organizationSettings.dto.response;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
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
        LocalDateTime updatedAt,
        List<DayOfWeek> workingDays
) {
    public OrganizationSettingsResponse(UUID id, UUID organizationId, LocalTime workingHoursStart, LocalTime workingHoursEnd, Integer annualLeaveDays, Integer probationPeriodMonths, Boolean carryOverLeave, Integer maxCarryOverDays, Integer payrollDay, Boolean automaticPayroll, String companyLanguage, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this(id, organizationId, workingHoursStart, workingHoursEnd, annualLeaveDays, probationPeriodMonths, carryOverLeave, maxCarryOverDays, payrollDay, automaticPayroll, companyLanguage, createdAt, updatedAt, List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY));
    }
}
