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
import com.workpulse.holiday.mapper.HolidayMapper;
import com.workpulse.holiday.repository.HolidayRepository;
import com.workpulse.holiday.service.HolidayService;
import com.workpulse.organization.entity.Organization;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class HolidayServiceImpl implements HolidayService {

    private final TenantService tenantService;
    private final HolidayRepository holidayRepository;
    private final AuditLogService auditLogService;

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public HolidayResponse create(CreateHolidayRequest request) {

        log.info("Creating holiday: {}", request.name());

        UUID organizationId = tenantService.getOrganizationId();

        Organization organization = tenantService.getCurrentOrganization();

        if (holidayRepository.existsByNameAndDateAndOrganizationId(
                request.name(),
                request.date(),
                organizationId
        )) {

            log.warn(
                    "Holiday already exists. Name: {}, Date: {}",
                    request.name(),
                    request.date()
            );

            throw new BusinessException(
                    "Holiday already exists for this date."
            );
        }

        Holiday holiday =
                HolidayMapper.toEntity(request, organization);

        Holiday savedHoliday =
                holidayRepository.save(holiday);

        auditLogService.log(
                AuditModule.HOLIDAY,
                AuditAction.CREATE,
                savedHoliday.getId(),
                "Holiday created: " + savedHoliday.getName()
        );

        log.info(
                "Holiday created successfully. Id: {}",
                savedHoliday.getId()
        );

        return HolidayMapper.toResponse(savedHoliday);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER', 'EMPLOYEE')")
    public Page<HolidayResponse> findAll(Pageable pageable) {

        log.info(
                "Fetching holidays. Page: {}, Size: {}",
                pageable.getPageNumber(),
                pageable.getPageSize()
        );

        return holidayRepository
                .findAllByOrganizationId(
                        tenantService.getOrganizationId(),
                        pageable
                )
                .map(HolidayMapper::toResponse);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER', 'EMPLOYEE')")
    public HolidayResponse findById(UUID id) {

        log.info("Fetching holiday. Id: {}", id);

        Holiday holiday = getHolidayById(id);

        return HolidayMapper.toResponse(holiday);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public HolidayResponse update(
            UUID id,
            UpdateHolidayRequest request
    ) {

        log.info("Updating holiday. Id: {}", id);

        Holiday holiday = getHolidayById(id);

        if (holidayRepository.existsByNameAndDateAndOrganizationIdAndIdNot(
                request.name(),
                request.date(),
                tenantService.getOrganizationId(),
                id
        )) {

            log.warn(
                    "Holiday update failed. Duplicate holiday detected."
            );

            throw new BusinessException(
                    "Holiday already exists for this date."
            );
        }

        holiday.setName(request.name());
        holiday.setDate(request.date());
        holiday.setDescription(request.description());
        holiday.setRecurring(request.recurring());

        Holiday updatedHoliday =
                holidayRepository.save(holiday);

        auditLogService.log(
                AuditModule.HOLIDAY,
                AuditAction.UPDATE,
                updatedHoliday.getId(),
                "Holiday updated: " + updatedHoliday.getName()
        );

        log.info(
                "Holiday updated successfully. Id: {}",
                id
        );

        return HolidayMapper.toResponse(updatedHoliday);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public void delete(UUID id) {

        log.info("Deleting holiday. Id: {}", id);

        Holiday holiday = getHolidayById(id);

        auditLogService.log(
                AuditModule.HOLIDAY,
                AuditAction.DELETE,
                holiday.getId(),
                "Holiday deleted: " + holiday.getName()
        );

        holidayRepository.delete(holiday);

        log.info(
                "Holiday deleted successfully. Id: {}",
                id
        );
    }

    private Holiday getHolidayById(UUID id) {

        UUID organizationId =
                tenantService.getOrganizationId();

        return holidayRepository
                .findByIdAndOrganizationId(
                        id,
                        organizationId
                )
                .orElseThrow(() -> {

                    log.warn(
                            "Holiday not found. Id: {}, Organization: {}",
                            id,
                            organizationId
                    );

                    return new ResourceNotFoundException(
                            "Holiday not found."
                    );
                });
    }

}