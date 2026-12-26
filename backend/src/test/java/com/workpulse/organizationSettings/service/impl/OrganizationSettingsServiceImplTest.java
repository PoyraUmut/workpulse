package com.workpulse.organizationSettings.service.impl;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.organization.entity.Organization;
import com.workpulse.organizationSettings.dto.request.UpdateOrganizationSettingsRequest;
import com.workpulse.organizationSettings.dto.response.OrganizationSettingsResponse;
import com.workpulse.organizationSettings.entity.OrganizationSettings;
import com.workpulse.organizationSettings.repository.OrganizationSettingsRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalTime;
import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrganizationSettingsServiceImplTest {
    @Mock TenantService tenantService;
    @Mock OrganizationSettingsRepository organizationSettingsRepository;
    @Mock AuditLogService auditLogService;
    @InjectMocks OrganizationSettingsServiceImpl organizationSettingsService;

    @Test void getSettings_shouldReturnMappedSettings_whenSettingsExist() {
        UUID organizationId=UUID.randomUUID(), settingsId=UUID.randomUUID(); Organization organization=mock(Organization.class); OrganizationSettings settings=settings(settingsId,organization); when(organization.getId()).thenReturn(organizationId); when(tenantService.getOrganizationId()).thenReturn(organizationId); when(organizationSettingsRepository.findByOrganizationId(organizationId)).thenReturn(Optional.of(settings));
        OrganizationSettingsResponse response=organizationSettingsService.getSettings();
        assertEquals(settingsId,response.id()); assertEquals(organizationId,response.organizationId()); verify(tenantService).getOrganizationId(); verify(organizationSettingsRepository).findByOrganizationId(organizationId); verifyNoMoreInteractions(tenantService,organizationSettingsRepository); verifyNoInteractions(auditLogService);
    }

    @Test void getSettings_shouldThrowResourceNotFoundException_whenSettingsDoNotExist() {
        UUID organizationId=UUID.randomUUID(); when(tenantService.getOrganizationId()).thenReturn(organizationId); when(organizationSettingsRepository.findByOrganizationId(organizationId)).thenReturn(Optional.empty());
        ResourceNotFoundException exception=assertThrows(ResourceNotFoundException.class,()->organizationSettingsService.getSettings());
        assertEquals("Organization settings not found.",exception.getMessage()); verify(tenantService,times(2)).getOrganizationId(); verify(organizationSettingsRepository).findByOrganizationId(organizationId); verifyNoInteractions(auditLogService);
    }

    @Test void update_shouldSaveAuditAndReturnMappedSettings_whenRequestIsValid() {
        UUID organizationId=UUID.randomUUID(), settingsId=UUID.randomUUID(); Organization organization=mock(Organization.class); OrganizationSettings settings=settings(settingsId,organization); UpdateOrganizationSettingsRequest request=request(); when(organization.getId()).thenReturn(organizationId); when(tenantService.getOrganizationId()).thenReturn(organizationId); when(organizationSettingsRepository.findByOrganizationId(organizationId)).thenReturn(Optional.of(settings)); when(organizationSettingsRepository.save(settings)).thenReturn(settings);
        OrganizationSettingsResponse response=organizationSettingsService.update(request);
        assertEquals(settingsId,response.id()); verify(settings).setWorkingHoursStart(request.workingHoursStart()); verify(settings).setWorkingHoursEnd(request.workingHoursEnd()); verify(settings).setWorkingDays(request.workingDays()); verify(settings).setAnnualLeaveDays(request.annualLeaveDays()); verify(settings).setProbationPeriodMonths(request.probationPeriodMonths()); verify(settings).setCarryOverLeave(request.carryOverLeave()); verify(settings).setMaxCarryOverDays(request.maxCarryOverDays()); verify(settings).setPayrollDay(request.payrollDay()); verify(settings).setAutomaticPayroll(request.automaticPayroll()); verify(settings).setCompanyLanguage(request.companyLanguage()); verify(organizationSettingsRepository).save(settings); verify(auditLogService).log(AuditModule.ORGANIZATION_SETTINGS,AuditAction.UPDATE,settingsId,"Organization settings updated.");
    }

    @Test void update_shouldThrowBusinessException_whenWorkingHoursAreInvalid() {
        UpdateOrganizationSettingsRequest request=new UpdateOrganizationSettingsRequest(LocalTime.of(18,0),LocalTime.of(9,0),20,3,true,5,25,true,"en");
        BusinessException exception=assertThrows(BusinessException.class,()->organizationSettingsService.update(request));
        assertEquals("Working hours start must be before working hours end.",exception.getMessage()); verifyNoInteractions(tenantService,organizationSettingsRepository,auditLogService);
    }

    @Test void update_shouldThrowBusinessException_whenNoWorkingDaysAreSelected() {
        UpdateOrganizationSettingsRequest request = new UpdateOrganizationSettingsRequest(
                LocalTime.of(9, 0), LocalTime.of(18, 0), 20, 3, true, 5, 25, true, "en", List.of()
        );
        BusinessException exception = assertThrows(BusinessException.class, () -> organizationSettingsService.update(request));
        assertEquals("At least one working day must be selected.", exception.getMessage());
        verifyNoInteractions(tenantService, organizationSettingsRepository, auditLogService);
    }

    @Test void update_shouldThrowBusinessException_whenCarryOverIsDisabledWithDays() {
        UpdateOrganizationSettingsRequest request=new UpdateOrganizationSettingsRequest(LocalTime.of(9,0),LocalTime.of(18,0),20,3,false,1,25,true,"en");
        BusinessException exception=assertThrows(BusinessException.class,()->organizationSettingsService.update(request));
        assertEquals("Max carry over days must be 0 when carry over leave is disabled.",exception.getMessage()); verifyNoInteractions(tenantService,organizationSettingsRepository,auditLogService);
    }

    @Test void update_shouldThrowResourceNotFoundException_whenSettingsDoNotExist() {
        UUID organizationId=UUID.randomUUID(); when(tenantService.getOrganizationId()).thenReturn(organizationId); when(organizationSettingsRepository.findByOrganizationId(organizationId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,()->organizationSettingsService.update(request())); verify(organizationSettingsRepository,never()).save(any()); verifyNoInteractions(auditLogService);
    }

    private UpdateOrganizationSettingsRequest request(){return new UpdateOrganizationSettingsRequest(LocalTime.of(9,0),LocalTime.of(18,0),20,3,true,5,25,true,"en");}
    private OrganizationSettings settings(UUID id,Organization organization){OrganizationSettings s=mock(OrganizationSettings.class); when(s.getId()).thenReturn(id); when(s.getOrganization()).thenReturn(organization); when(s.getWorkingHoursStart()).thenReturn(LocalTime.of(9,0)); when(s.getWorkingHoursEnd()).thenReturn(LocalTime.of(18,0)); when(s.getAnnualLeaveDays()).thenReturn(20); when(s.getProbationPeriodMonths()).thenReturn(3); when(s.getCarryOverLeave()).thenReturn(true); when(s.getMaxCarryOverDays()).thenReturn(5); when(s.getPayrollDay()).thenReturn(25); when(s.getAutomaticPayroll()).thenReturn(true); when(s.getCompanyLanguage()).thenReturn("en"); return s;}
}
