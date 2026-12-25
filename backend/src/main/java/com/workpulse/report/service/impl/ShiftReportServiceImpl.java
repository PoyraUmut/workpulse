package com.workpulse.report.service.impl;

import com.workpulse.common.security.TenantService;
import com.workpulse.report.dto.response.ShiftReportSummaryResponse;
import com.workpulse.shift.repository.ShiftAssignmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ShiftReportServiceImpl {

    private final ShiftAssignmentRepository shiftAssignmentRepository;
    private final TenantService tenantService;

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public ShiftReportSummaryResponse getSummary() {
        UUID organizationId = tenantService.getOrganizationId();
        LocalDateTime now = LocalDateTime.now();
        return new ShiftReportSummaryResponse(
                shiftAssignmentRepository.countByOrganization_IdAndActiveTrue(organizationId),
                shiftAssignmentRepository.countByOrganization_IdAndActiveTrueAndStartAtGreaterThan(organizationId, now),
                shiftAssignmentRepository.countByOrganization_IdAndActiveTrueAndStartAtLessThanEqualAndEndAtGreaterThan(organizationId, now, now),
                shiftAssignmentRepository.countByOrganization_IdAndActiveTrueAndEndAtLessThanEqual(organizationId, now)
        );
    }
}
