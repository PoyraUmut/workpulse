package com.workpulse.report.service.impl;

import com.workpulse.common.security.TenantService;
import com.workpulse.leave.enums.LeaveStatus;
import com.workpulse.leave.repository.LeaveRepository;
import com.workpulse.report.dto.response.LeaveSummaryResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LeaveReportServiceImplTest {
    @Mock private LeaveRepository leaveRepository; @Mock private TenantService tenantService; @InjectMocks private LeaveReportServiceImpl leaveReportService;
    @Test void getLeaveSummary_shouldReturnCurrentOrganizationMetrics() {
        // Arrange
        UUID organizationId = UUID.randomUUID(); when(tenantService.getOrganizationId()).thenReturn(organizationId); when(leaveRepository.countByEmployeeOrganizationIdAndStatus(organizationId, LeaveStatus.PENDING)).thenReturn(2L); when(leaveRepository.countByEmployeeOrganizationIdAndStatus(organizationId, LeaveStatus.APPROVED)).thenReturn(5L); when(leaveRepository.countByEmployeeOrganizationIdAndStatus(organizationId, LeaveStatus.REJECTED)).thenReturn(1L); when(leaveRepository.countByEmployeeOrganizationId(organizationId)).thenReturn(8L);
        // Act
        LeaveSummaryResponse response = leaveReportService.getLeaveSummary();
        // Assert
        assertEquals(2L, response.pendingLeaves()); assertEquals(5L, response.approvedLeaves()); assertEquals(1L, response.rejectedLeaves()); assertEquals(8L, response.totalLeaves()); verify(tenantService).getOrganizationId(); verify(leaveRepository).countByEmployeeOrganizationIdAndStatus(organizationId, LeaveStatus.PENDING); verify(leaveRepository).countByEmployeeOrganizationIdAndStatus(organizationId, LeaveStatus.APPROVED); verify(leaveRepository).countByEmployeeOrganizationIdAndStatus(organizationId, LeaveStatus.REJECTED); verify(leaveRepository).countByEmployeeOrganizationId(organizationId); verifyNoMoreInteractions(tenantService, leaveRepository);
    }
}
