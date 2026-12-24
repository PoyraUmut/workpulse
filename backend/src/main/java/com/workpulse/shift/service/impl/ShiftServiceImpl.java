package com.workpulse.shift.service.impl;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.organization.entity.Organization;
import com.workpulse.shift.dto.request.CreateShiftRequest;
import com.workpulse.shift.dto.request.UpdateShiftRequest;
import com.workpulse.shift.dto.response.ShiftResponse;
import com.workpulse.shift.entity.Shift;
import com.workpulse.shift.mapper.ShiftMapper;
import com.workpulse.shift.repository.ShiftRepository;
import com.workpulse.shift.service.ShiftService;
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
public class ShiftServiceImpl implements ShiftService {

    private final ShiftRepository shiftRepository;
    private final TenantService tenantService;
    private final AuditLogService auditLogService;

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER')")
    public ShiftResponse create(CreateShiftRequest request) {

        log.info("Creating shift: {}", request.name());

        UUID organizationId = tenantService.getOrganizationId();

        if (shiftRepository.existsByNameIgnoreCaseAndOrganization_Id(
                request.name(),
                organizationId
        )) {

            log.warn("Shift already exists. Name: {}", request.name());

            throw new BusinessException("Shift name already exists.");
        }

        Organization organization = tenantService.getCurrentOrganization();

        Shift shift = ShiftMapper.toEntity(request, organization);

        Shift savedShift = shiftRepository.save(shift);

        auditLogService.log(
                AuditModule.SHIFT,
                AuditAction.CREATE,
                savedShift.getId(),
                "Shift created: " + savedShift.getName()
        );

        log.info("Shift created successfully. Id: {}", savedShift.getId());

        return ShiftMapper.toResponse(savedShift);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER', 'EMPLOYEE')")
    public Page<ShiftResponse> findAll(Pageable pageable) {

        log.info(
                "Fetching shifts. Page: {}, Size: {}",
                pageable.getPageNumber(),
                pageable.getPageSize()
        );

        return shiftRepository
                .findAllByOrganization_Id(
                        tenantService.getOrganizationId(),
                        pageable
                )
                .map(ShiftMapper::toResponse);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER', 'EMPLOYEE')")
    public ShiftResponse findById(UUID id) {

        log.info("Fetching shift. Id: {}", id);

        return ShiftMapper.toResponse(getShiftById(id));
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER')")
    public ShiftResponse update(UUID id, UpdateShiftRequest request) {

        log.info("Updating shift. Id: {}", id);

        Shift shift = getShiftById(id);

        if (shiftRepository.existsByNameIgnoreCaseAndOrganization_IdAndIdNot(
                request.name(),
                tenantService.getOrganizationId(),
                id
        )) {

            log.warn("Shift update failed. Name already exists: {}", request.name());

            throw new BusinessException("Shift name already exists.");
        }

        ShiftMapper.updateEntity(shift, request);

        Shift updatedShift = shiftRepository.save(shift);

        auditLogService.log(
                AuditModule.SHIFT,
                AuditAction.UPDATE,
                updatedShift.getId(),
                "Shift updated: " + updatedShift.getName()
        );

        log.info("Shift updated successfully. Id: {}", id);

        return ShiftMapper.toResponse(updatedShift);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER')")
    public void delete(UUID id) {

        log.info("Deleting shift. Id: {}", id);

        Shift shift = getShiftById(id);

        if (!shift.getActive()) {
            throw new BusinessException("Shift is already inactive.");
        }

        shift.setActive(false);

        Shift updatedShift = shiftRepository.save(shift);

        auditLogService.log(
                AuditModule.SHIFT,
                AuditAction.DELETE,
                updatedShift.getId(),
                "Shift deactivated: " + updatedShift.getName()
        );

        log.info("Shift deactivated successfully. Id: {}", id);
    }

    private Shift getShiftById(UUID id) {

        UUID organizationId = tenantService.getOrganizationId();

        return shiftRepository
                .findByIdAndOrganization_Id(id, organizationId)
                .orElseThrow(() -> {

                    log.warn(
                            "Shift not found. Id: {}, Organization: {}",
                            id,
                            organizationId
                    );

                    return new ResourceNotFoundException("Shift not found.");
                });
    }

}