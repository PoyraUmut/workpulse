package com.workpulse.organizationSettings.mapper;

import com.workpulse.organizationSettings.dto.response.OrganizationSettingsResponse;
import com.workpulse.organizationSettings.entity.OrganizationSettings;

public final class OrganizationSettingsMapper {

    private OrganizationSettingsMapper() {
    }

    public static OrganizationSettingsResponse toResponse(OrganizationSettings settings) {
        return new OrganizationSettingsResponse(
                settings.getId(),
                settings.getOrganization().getId(),
                settings.getWorkingHoursStart(),
                settings.getWorkingHoursEnd(),
                settings.getAnnualLeaveDays(),
                settings.getProbationPeriodMonths(),
                settings.getCarryOverLeave(),
                settings.getMaxCarryOverDays(),
                settings.getPayrollDay(),
                settings.getAutomaticPayroll(),
                settings.getCompanyLanguage(),
                settings.getCreatedAt(),
                settings.getUpdatedAt(),
                settings.getWorkingDays()
        );
    }
}
