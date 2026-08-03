package com.workpulse.report.service.impl;

import com.workpulse.common.security.TenantService;
import com.workpulse.department.enums.DepartmentStatus;
import com.workpulse.department.repository.DepartmentRepository;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.report.dto.response.DepartmentSummaryResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DepartmentReportServiceImplTest {
 @Mock DepartmentRepository departmentRepository; @Mock EmployeeRepository employeeRepository; @Mock TenantService tenantService; @InjectMocks DepartmentReportServiceImpl departmentReportService;
 @Test void getDepartmentSummary_shouldCalculateAverage_whenDepartmentsExist() {
  // Arrange
  UUID id=UUID.randomUUID(); when(tenantService.getOrganizationId()).thenReturn(id); when(departmentRepository.countByOrganizationId(id)).thenReturn(4L); when(departmentRepository.countByOrganizationIdAndStatus(id, DepartmentStatus.ACTIVE)).thenReturn(3L); when(employeeRepository.countByOrganizationIdAndStatus(id, EmployeeStatus.ACTIVE)).thenReturn(10L);
  // Act
  DepartmentSummaryResponse r=departmentReportService.getDepartmentSummary();
  // Assert
  assertEquals(4L,r.totalDepartments()); assertEquals(3L,r.activeDepartments()); assertEquals(10L,r.totalEmployees()); assertEquals(new BigDecimal("2.50"),r.averageEmployeesPerDepartment()); verify(tenantService).getOrganizationId(); verify(departmentRepository).countByOrganizationId(id); verify(departmentRepository).countByOrganizationIdAndStatus(id,DepartmentStatus.ACTIVE); verify(employeeRepository).countByOrganizationIdAndStatus(id,EmployeeStatus.ACTIVE); verifyNoMoreInteractions(tenantService,departmentRepository,employeeRepository);
 }
 @Test void getDepartmentSummary_shouldReturnZeroAverage_whenNoDepartmentsExist() {
  // Arrange
  UUID id=UUID.randomUUID(); when(tenantService.getOrganizationId()).thenReturn(id); when(departmentRepository.countByOrganizationId(id)).thenReturn(0L); when(departmentRepository.countByOrganizationIdAndStatus(id,DepartmentStatus.ACTIVE)).thenReturn(0L); when(employeeRepository.countByOrganizationIdAndStatus(id,EmployeeStatus.ACTIVE)).thenReturn(0L);
  // Act
  DepartmentSummaryResponse r=departmentReportService.getDepartmentSummary();
  // Assert
  assertEquals(BigDecimal.ZERO,r.averageEmployeesPerDepartment()); verify(tenantService).getOrganizationId(); verify(departmentRepository).countByOrganizationId(id); verify(departmentRepository).countByOrganizationIdAndStatus(id,DepartmentStatus.ACTIVE); verify(employeeRepository).countByOrganizationIdAndStatus(id,EmployeeStatus.ACTIVE); verifyNoMoreInteractions(tenantService,departmentRepository,employeeRepository);
 }
}
