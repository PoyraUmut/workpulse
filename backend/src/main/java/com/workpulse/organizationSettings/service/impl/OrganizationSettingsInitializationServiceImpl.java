package com.workpulse.organizationSettings.service.impl;

import com.workpulse.organization.entity.Organization;
import com.workpulse.organizationSettings.entity.OrganizationSettings;
import com.workpulse.organizationSettings.repository.OrganizationSettingsRepository;
import com.workpulse.organizationSettings.service.OrganizationSettingsInitializationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.time.DayOfWeek;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrganizationSettingsInitializationServiceImpl
        implements OrganizationSettingsInitializationService {

    private final OrganizationSettingsRepository organizationSettingsRepository;

    @Override
    public void initializeDefaultSettings(Organization organization) {

        if (organizationSettingsRepository.existsByOrganizationId(organization.getId())) {
            return;
        }

        OrganizationSettings settings = new OrganizationSettings();

        settings.setOrganization(organization);

        settings.setWorkingHoursStart(LocalTime.of(9, 0));
        settings.setWorkingHoursEnd(LocalTime.of(18, 0));
        settings.setWorkingDays(List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY));

        settings.setAnnualLeaveDays(14);
        settings.setProbationPeriodMonths(2);

        settings.setCarryOverLeave(false);
        settings.setMaxCarryOverDays(0);

        settings.setPayrollDay(1);
        settings.setAutomaticPayroll(false);

        settings.setCompanyLanguage("tr");

        organizationSettingsRepository.save(settings);

        log.info(
                "Default organization settings initialized. Organization Id: {}",
                organization.getId()
        );
    }

}