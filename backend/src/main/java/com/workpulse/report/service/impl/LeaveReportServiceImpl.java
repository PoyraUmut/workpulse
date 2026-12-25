package com.workpulse.report.service.impl;

import com.workpulse.common.security.TenantService;
import com.workpulse.leave.enums.LeaveStatus;
import com.workpulse.leave.repository.LeaveRepository;
import com.workpulse.report.dto.response.LeaveSummaryResponse;
import com.workpulse.report.service.LeaveReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LeaveReportServiceImpl implements LeaveReportService {

    private final LeaveRepository leaveRepository;
    private final TenantService tenantService;

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public LeaveSummaryResponse getLeaveSummary() {

        UUID organizationId = tenantService.getOrganizationId();

        long pendingLeaves = leaveRepository.countByEmployeeOrganizationIdAndStatus(
                organizationId,
                LeaveStatus.PENDING
        );

        long approvedLeaves = leaveRepository.countByEmployeeOrganizationIdAndStatus(
                organizationId,
                LeaveStatus.APPROVED
        );

        long rejectedLeaves = leaveRepository.countByEmployeeOrganizationIdAndStatus(
                organizationId,
                LeaveStatus.REJECTED
        );

        long totalLeaves = leaveRepository.countByEmployeeOrganizationId(
                organizationId
        );

        return new LeaveSummaryResponse(
                pendingLeaves,
                approvedLeaves,
                rejectedLeaves,
                totalLeaves
        );
    }
}