package com.workpulse.organizationSettings.service.impl;

import com.workpulse.organization.entity.Organization;
import com.workpulse.organizationSettings.entity.OrganizationSettings;
import com.workpulse.organizationSettings.repository.OrganizationSettingsRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalTime;
import java.time.DayOfWeek;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrganizationSettingsInitializationServiceImplTest {
    @Mock OrganizationSettingsRepository organizationSettingsRepository;
    @InjectMocks OrganizationSettingsInitializationServiceImpl organizationSettingsInitializationService;

    @Test
    void initializeDefaultSettings_shouldCreateDefaultSettings_whenSettingsDoNotExist() {
        // Arrange
        UUID organizationId = UUID.randomUUID();
        Organization organization = mock(Organization.class);
        ArgumentCaptor<OrganizationSettings> captor = ArgumentCaptor.forClass(OrganizationSettings.class);
        when(organization.getId()).thenReturn(organizationId);
        when(organizationSettingsRepository.existsByOrganizationId(organizationId)).thenReturn(false);

        // Act
        organizationSettingsInitializationService.initializeDefaultSettings(organization);

        // Assert
        verify(organizationSettingsRepository).existsByOrganizationId(organizationId);
        verify(organizationSettingsRepository).save(captor.capture());
        verifyNoMoreInteractions(organizationSettingsRepository);
        OrganizationSettings settings = captor.getValue();
        assertEquals(organization, settings.getOrganization());
        assertEquals(LocalTime.of(9, 0), settings.getWorkingHoursStart());
        assertEquals(LocalTime.of(18, 0), settings.getWorkingHoursEnd());
        assertEquals(List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY), settings.getWorkingDays());
        assertEquals(14, settings.getAnnualLeaveDays());
        assertEquals(2, settings.getProbationPeriodMonths());
        assertEquals(false, settings.getCarryOverLeave());
        assertEquals(0, settings.getMaxCarryOverDays());
        assertEquals(1, settings.getPayrollDay());
        assertEquals(false, settings.getAutomaticPayroll());
        assertEquals("tr", settings.getCompanyLanguage());
    }

    @Test
    void initializeDefaultSettings_shouldNotSave_whenSettingsAlreadyExist() {
        // Arrange
        UUID organizationId = UUID.randomUUID();
        Organization organization = mock(Organization.class);
        when(organization.getId()).thenReturn(organizationId);
        when(organizationSettingsRepository.existsByOrganizationId(organizationId)).thenReturn(true);

        // Act
        organizationSettingsInitializationService.initializeDefaultSettings(organization);

        // Assert
        verify(organizationSettingsRepository).existsByOrganizationId(organizationId);
        verify(organizationSettingsRepository, never()).save(any(OrganizationSettings.class));
        verifyNoMoreInteractions(organizationSettingsRepository);
    }
}
