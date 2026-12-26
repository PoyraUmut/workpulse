package com.workpulse.organizationSettings.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

public record UpdateOrganizationSettingsRequest(
        @NotNull(message = "Working hours start is required")
        LocalTime workingHoursStart,
        @NotNull(message = "Working hours end is required")
        LocalTime workingHoursEnd,
        @NotNull(message = "Annual leave days is required")
        @Min(value = 0, message = "Annual leave days cannot be negative")
        Integer annualLeaveDays,
        @NotNull(message = "Probation period is required")
        @Min(value = 0, message = "Probation period cannot be negative")
        Integer probationPeriodMonths,
        @NotNull(message = "Carry over leave setting is required")
        Boolean carryOverLeave,
        @NotNull(message = "Max carry over days is required")
        @Min(value = 0, message = "Max carry over days cannot be negative")
        Integer maxCarryOverDays,
        @NotNull(message = "Payroll day is required")
        @Min(value = 1, message = "Payroll day must be between 1 and 31")
        @Max(value = 31, message = "Payroll day must be between 1 and 31")
        Integer payrollDay,
        @NotNull(message = "Automatic payroll setting is required")
        Boolean automaticPayroll,
        @NotBlank(message = "Company language is required")
        String companyLanguage,
        @NotNull(message = "Working days are required")
        @NotEmpty(message = "At least one working day must be selected")
        List<DayOfWeek> workingDays
) {
    public UpdateOrganizationSettingsRequest(LocalTime workingHoursStart, LocalTime workingHoursEnd, Integer annualLeaveDays, Integer probationPeriodMonths, Boolean carryOverLeave, Integer maxCarryOverDays, Integer payrollDay, Boolean automaticPayroll, String companyLanguage) {
        this(workingHoursStart, workingHoursEnd, annualLeaveDays, probationPeriodMonths, carryOverLeave, maxCarryOverDays, payrollDay, automaticPayroll, companyLanguage, List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY));
    }
}
