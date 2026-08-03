package com.workpulse.holiday.service.impl;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.holiday.dto.request.CreateHolidayRequest;
import com.workpulse.holiday.dto.request.UpdateHolidayRequest;
import com.workpulse.holiday.dto.response.HolidayResponse;
import com.workpulse.holiday.entity.Holiday;
import com.workpulse.holiday.repository.HolidayRepository;
import com.workpulse.organization.entity.Organization;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HolidayServiceImplTest {

    @Mock TenantService tenantService;
    @Mock HolidayRepository holidayRepository;
    @Mock AuditLogService auditLogService;

    @InjectMocks HolidayServiceImpl holidayService;

    @Test
    void create_shouldSaveHolidayLogAuditEntryAndReturnResponse_whenHolidayIsAvailable() {
        UUID organizationId = UUID.randomUUID();
        UUID holidayId = UUID.randomUUID();
        CreateHolidayRequest request = createRequest();
        Organization organization = mock(Organization.class);
        Holiday savedHoliday = holiday(holidayId, request);
        ArgumentCaptor<Holiday> holidayCaptor = ArgumentCaptor.forClass(Holiday.class);

        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(tenantService.getCurrentOrganization()).thenReturn(organization);
        when(holidayRepository.existsByNameAndDateAndOrganizationId(
                request.name(), request.date(), organizationId
        )).thenReturn(false);
        when(holidayRepository.save(any(Holiday.class))).thenReturn(savedHoliday);

        HolidayResponse response = holidayService.create(request);

        verify(tenantService).getOrganizationId();
        verify(tenantService).getCurrentOrganization();
        verify(holidayRepository).existsByNameAndDateAndOrganizationId(
                request.name(), request.date(), organizationId
        );
        verify(holidayRepository).save(holidayCaptor.capture());
        verify(auditLogService).log(
                AuditModule.HOLIDAY,
                AuditAction.CREATE,
                holidayId,
                "Holiday created: " + request.name()
        );
        verifyNoMoreInteractions(tenantService, holidayRepository, auditLogService);

        Holiday capturedHoliday = holidayCaptor.getValue();
        assertEquals(request.name(), capturedHoliday.getName());
        assertEquals(request.date(), capturedHoliday.getDate());
        assertEquals(request.description(), capturedHoliday.getDescription());
        assertEquals(request.recurring(), capturedHoliday.getRecurring());
        assertEquals(organization, capturedHoliday.getOrganization());
        assertEquals(holidayId, response.id());
        assertEquals(request.name(), response.name());
    }

    @Test
    void create_shouldThrowBusinessException_whenHolidayAlreadyExists() {
        UUID organizationId = UUID.randomUUID();
        CreateHolidayRequest request = createRequest();

        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(tenantService.getCurrentOrganization()).thenReturn(new Organization());
        when(holidayRepository.existsByNameAndDateAndOrganizationId(
                request.name(), request.date(), organizationId
        )).thenReturn(true);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> holidayService.create(request)
        );

        assertEquals("Holiday already exists for this date.", exception.getMessage());
        verify(tenantService).getOrganizationId();
        verify(tenantService).getCurrentOrganization();
        verify(holidayRepository).existsByNameAndDateAndOrganizationId(
                request.name(), request.date(), organizationId
        );
        verifyNoMoreInteractions(tenantService, holidayRepository);
        verifyNoInteractions(auditLogService);
    }

    @Test
    void findAll_shouldReturnMappedHolidaysForCurrentOrganization() {
        UUID organizationId = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 10);
        Holiday holiday = holiday(UUID.randomUUID(), createRequest());

        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(holidayRepository.findAllByOrganizationId(organizationId, pageable))
                .thenReturn(new PageImpl<>(List.of(holiday), pageable, 1));

        Page<HolidayResponse> responsePage = holidayService.findAll(pageable);

        assertEquals(1, responsePage.getTotalElements());
        assertEquals(holiday.getId(), responsePage.getContent().getFirst().id());
        verify(tenantService).getOrganizationId();
        verify(holidayRepository).findAllByOrganizationId(organizationId, pageable);
        verifyNoMoreInteractions(tenantService, holidayRepository);
        verifyNoInteractions(auditLogService);
    }

    @Test
    void findById_shouldReturnMappedHoliday_whenHolidayExists() {
        UUID organizationId = UUID.randomUUID();
        UUID holidayId = UUID.randomUUID();
        Holiday holiday = holiday(holidayId, createRequest());

        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(holidayRepository.findByIdAndOrganizationId(holidayId, organizationId))
                .thenReturn(Optional.of(holiday));

        HolidayResponse response = holidayService.findById(holidayId);

        assertEquals(holidayId, response.id());
        assertEquals(holiday.getName(), response.name());
        verify(tenantService).getOrganizationId();
        verify(holidayRepository).findByIdAndOrganizationId(holidayId, organizationId);
        verifyNoMoreInteractions(tenantService, holidayRepository);
        verifyNoInteractions(auditLogService);
    }

    @Test
    void findById_shouldThrowResourceNotFoundException_whenHolidayDoesNotExist() {
        UUID organizationId = UUID.randomUUID();
        UUID holidayId = UUID.randomUUID();

        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(holidayRepository.findByIdAndOrganizationId(holidayId, organizationId))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> holidayService.findById(holidayId)
        );

        assertEquals("Holiday not found.", exception.getMessage());
        verify(tenantService).getOrganizationId();
        verify(holidayRepository).findByIdAndOrganizationId(holidayId, organizationId);
        verifyNoMoreInteractions(tenantService, holidayRepository);
        verifyNoInteractions(auditLogService);
    }

    @Test
    void update_shouldSaveLogAuditEntryAndReturnResponse_whenHolidayIsAvailable() {
        UUID organizationId = UUID.randomUUID();
        UUID holidayId = UUID.randomUUID();
        UpdateHolidayRequest request = updateRequest();
        Holiday existingHoliday = mock(Holiday.class);
        Holiday updatedHoliday = holiday(holidayId, request);

        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(holidayRepository.findByIdAndOrganizationId(holidayId, organizationId))
                .thenReturn(Optional.of(existingHoliday));
        when(holidayRepository.existsByNameAndDateAndOrganizationIdAndIdNot(
                request.name(), request.date(), organizationId, holidayId
        )).thenReturn(false);
        when(holidayRepository.save(existingHoliday)).thenReturn(updatedHoliday);

        HolidayResponse response = holidayService.update(holidayId, request);

        assertEquals(holidayId, response.id());
        assertEquals(request.name(), response.name());
        verify(existingHoliday).setName(request.name());
        verify(existingHoliday).setDate(request.date());
        verify(existingHoliday).setDescription(request.description());
        verify(existingHoliday).setRecurring(request.recurring());
        verify(holidayRepository).save(existingHoliday);
        verify(auditLogService).log(
                AuditModule.HOLIDAY,
                AuditAction.UPDATE,
                holidayId,
                "Holiday updated: " + request.name()
        );
    }

    @Test
    void update_shouldThrowBusinessException_whenDuplicateHolidayExists() {
        UUID organizationId = UUID.randomUUID();
        UUID holidayId = UUID.randomUUID();
        UpdateHolidayRequest request = updateRequest();
        Holiday holiday = mock(Holiday.class);

        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(holidayRepository.findByIdAndOrganizationId(holidayId, organizationId))
                .thenReturn(Optional.of(holiday));
        when(holidayRepository.existsByNameAndDateAndOrganizationIdAndIdNot(
                request.name(), request.date(), organizationId, holidayId
        )).thenReturn(true);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> holidayService.update(holidayId, request)
        );

        assertEquals("Holiday already exists for this date.", exception.getMessage());
        verify(holidayRepository, never()).save(any(Holiday.class));
        verifyNoInteractions(auditLogService);
    }

    @Test
    void update_shouldThrowResourceNotFoundException_whenHolidayDoesNotExist() {
        UUID organizationId = UUID.randomUUID();
        UUID holidayId = UUID.randomUUID();

        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(holidayRepository.findByIdAndOrganizationId(holidayId, organizationId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> holidayService.update(holidayId, updateRequest())
        );

        verify(holidayRepository, never()).save(any(Holiday.class));
        verifyNoInteractions(auditLogService);
    }

    @Test
    void delete_shouldLogAuditEntryAndDeleteHoliday_whenHolidayExists() {
        UUID organizationId = UUID.randomUUID();
        UUID holidayId = UUID.randomUUID();
        Holiday holiday = mock(Holiday.class);
        when(holiday.getId()).thenReturn(holidayId);
        when(holiday.getName()).thenReturn("Republic Day");

        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(holidayRepository.findByIdAndOrganizationId(holidayId, organizationId))
                .thenReturn(Optional.of(holiday));

        holidayService.delete(holidayId);

        verify(auditLogService).log(
                AuditModule.HOLIDAY,
                AuditAction.DELETE,
                holidayId,
                "Holiday deleted: " + holiday.getName()
        );
        verify(holidayRepository).delete(holiday);
    }

    @Test
    void delete_shouldThrowResourceNotFoundException_whenHolidayDoesNotExist() {
        UUID organizationId = UUID.randomUUID();
        UUID holidayId = UUID.randomUUID();

        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(holidayRepository.findByIdAndOrganizationId(holidayId, organizationId))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> holidayService.delete(holidayId));

        verify(holidayRepository, never()).delete(any(Holiday.class));
        verifyNoInteractions(auditLogService);
    }

    private CreateHolidayRequest createRequest() {
        return new CreateHolidayRequest(
                "Republic Day",
                LocalDate.of(2026, 10, 29),
                "National holiday",
                true
        );
    }

    private UpdateHolidayRequest updateRequest() {
        return new UpdateHolidayRequest(
                "Victory Day",
                LocalDate.of(2026, 8, 30),
                "Updated national holiday",
                false
        );
    }

    private Holiday holiday(UUID id, CreateHolidayRequest request) {
        Holiday holiday = mock(Holiday.class);
        when(holiday.getId()).thenReturn(id);
        when(holiday.getName()).thenReturn(request.name());
        when(holiday.getDate()).thenReturn(request.date());
        when(holiday.getDescription()).thenReturn(request.description());
        when(holiday.getRecurring()).thenReturn(request.recurring());
        return holiday;
    }

    private Holiday holiday(UUID id, UpdateHolidayRequest request) {
        Holiday holiday = mock(Holiday.class);
        when(holiday.getId()).thenReturn(id);
        when(holiday.getName()).thenReturn(request.name());
        when(holiday.getDate()).thenReturn(request.date());
        when(holiday.getDescription()).thenReturn(request.description());
        when(holiday.getRecurring()).thenReturn(request.recurring());
        return holiday;
    }
}
