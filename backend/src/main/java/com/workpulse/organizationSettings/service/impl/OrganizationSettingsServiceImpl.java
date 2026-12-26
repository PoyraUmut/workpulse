package com.workpulse.organizationSettings.service.impl;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.organizationSettings.dto.request.UpdateOrganizationSettingsRequest;
import com.workpulse.organizationSettings.dto.response.OrganizationSettingsResponse;
import com.workpulse.organizationSettings.entity.OrganizationSettings;
import com.workpulse.organizationSettings.mapper.OrganizationSettingsMapper;
import com.workpulse.organizationSettings.repository.OrganizationSettingsRepository;
import com.workpulse.organizationSettings.service.OrganizationSettingsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrganizationSettingsServiceImpl implements OrganizationSettingsService {

    private final TenantService tenantService;
    private final OrganizationSettingsRepository organizationSettingsRepository;
    private final AuditLogService auditLogService;

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER', 'EMPLOYEE')")
    public OrganizationSettingsResponse getSettings() {

        log.info("Fetching organization settings.");

        OrganizationSettings settings = getOrganizationSettings();

        return OrganizationSettingsMapper.toResponse(settings);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public OrganizationSettingsResponse update(UpdateOrganizationSettingsRequest request) {

        log.info("Updating organization settings.");

        if (!request.workingHoursStart().isBefore(request.workingHoursEnd())) {

            throw new BusinessException(
                    "Working hours start must be before working hours end."
            );
        }

        if (request.workingDays() == null || request.workingDays().isEmpty()) {
            throw new BusinessException("At least one working day must be selected.");
        }

        if (request.workingDays().stream().distinct().count() != request.workingDays().size()) {
            throw new BusinessException("Working days cannot contain duplicates.");
        }

        if (!request.carryOverLeave() && request.maxCarryOverDays() > 0) {

            throw new BusinessException(
                    "Max carry over days must be 0 when carry over leave is disabled."
            );
        }

        OrganizationSettings settings = getOrganizationSettings();

        settings.setWorkingHoursStart(request.workingHoursStart());
        settings.setWorkingHoursEnd(request.workingHoursEnd());
        settings.setWorkingDays(request.workingDays().stream().sorted().toList());
        settings.setAnnualLeaveDays(request.annualLeaveDays());
        settings.setProbationPeriodMonths(request.probationPeriodMonths());

        settings.setCarryOverLeave(request.carryOverLeave());
        settings.setMaxCarryOverDays(request.maxCarryOverDays());

        settings.setPayrollDay(request.payrollDay());
        settings.setAutomaticPayroll(request.automaticPayroll());

        settings.setCompanyLanguage(request.companyLanguage());

        OrganizationSettings updatedSettings =
                organizationSettingsRepository.save(settings);

        auditLogService.log(
                AuditModule.ORGANIZATION_SETTINGS,
                AuditAction.UPDATE,
                updatedSettings.getId(),
                "Organization settings updated."
        );

        log.info(
                "Organization settings updated successfully. Organization: {}",
                tenantService.getOrganizationId()
        );

        return OrganizationSettingsMapper.toResponse(updatedSettings);
    }

    private OrganizationSettings getOrganizationSettings() {

        return organizationSettingsRepository
                .findByOrganizationId(tenantService.getOrganizationId())
                .orElseThrow(() -> {

                    log.warn(
                            "Organization settings not found. Organization: {}",
                            tenantService.getOrganizationId()
                    );

                    return new ResourceNotFoundException(
                            "Organization settings not found."
                    );
                });
    }

}