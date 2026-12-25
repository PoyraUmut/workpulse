package com.workpulse.report.service.impl;

import com.workpulse.common.security.TenantService;
import com.workpulse.payroll.repository.PayrollRepository;
import com.workpulse.report.dto.response.PayrollSummaryResponse;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import com.workpulse.report.controller.PayrollReportController;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PayrollReportServiceImplTest {
    @Mock private PayrollRepository payrollRepository; @Mock private TenantService tenantService; @InjectMocks private PayrollReportServiceImpl payrollReportService;
    @Test void getPayrollSummary_shouldRequireAdminAtServiceAndControllerBoundaries() throws Exception {
        PreAuthorize serviceAuthorization = PayrollReportServiceImpl.class
                .getMethod("getPayrollSummary")
                .getAnnotation(PreAuthorize.class);
        PreAuthorize controllerAuthorization = PayrollReportController.class
                .getMethod("getPayrollSummary")
                .getAnnotation(PreAuthorize.class);

        assertEquals("hasRole('ADMIN')", serviceAuthorization.value());
        assertEquals("hasRole('ADMIN')", controllerAuthorization.value());
    }

    @Test void getPayrollSummary_shouldReturnCurrentOrganizationMetrics() {
        // Arrange
        UUID organizationId = UUID.randomUUID(); BigDecimal total = new BigDecimal("1000.00"); BigDecimal average = new BigDecimal("500.00"); BigDecimal highest = new BigDecimal("600.00"); BigDecimal lowest = new BigDecimal("400.00"); when(tenantService.getOrganizationId()).thenReturn(organizationId); when(payrollRepository.countByEmployeeOrganizationId(organizationId)).thenReturn(2L); when(payrollRepository.getTotalNetSalary(organizationId)).thenReturn(total); when(payrollRepository.getAverageNetSalary(organizationId)).thenReturn(average); when(payrollRepository.getHighestNetSalary(organizationId)).thenReturn(highest); when(payrollRepository.getLowestNetSalary(organizationId)).thenReturn(lowest);
        // Act
        PayrollSummaryResponse response = payrollReportService.getPayrollSummary();
        // Assert
        assertEquals(2L, response.totalPayrolls()); assertEquals(total, response.totalNetSalary()); assertEquals(average, response.averageNetSalary()); assertEquals(highest, response.highestNetSalary()); assertEquals(lowest, response.lowestNetSalary()); verify(tenantService).getOrganizationId(); verify(payrollRepository).countByEmployeeOrganizationId(organizationId); verify(payrollRepository).getTotalNetSalary(organizationId); verify(payrollRepository).getAverageNetSalary(organizationId); verify(payrollRepository).getHighestNetSalary(organizationId); verify(payrollRepository).getLowestNetSalary(organizationId); verifyNoMoreInteractions(tenantService, payrollRepository);
    }
}
