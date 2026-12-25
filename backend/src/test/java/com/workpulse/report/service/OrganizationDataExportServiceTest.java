package com.workpulse.report.service;

import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.attendance.repository.AttendanceCorrectionRepository;
import com.workpulse.auth.entity.User;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.branch.repository.BranchRepository;
import com.workpulse.department.repository.DepartmentRepository;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.common.security.TenantService;
import com.workpulse.document.repository.DocumentRepository;
import com.workpulse.document.storage.FileStorageService;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.leave.repository.LeaveRepository;
import com.workpulse.leave.repository.LeaveBalanceEntryRepository;
import com.workpulse.organization.entity.Organization;
import com.workpulse.organization.repository.OrganizationRepository;
import com.workpulse.payroll.repository.PayrollRepository;
import com.workpulse.payroll.repository.PayrollPeriodRepository;
import com.workpulse.shift.repository.ShiftAssignmentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

import java.io.ByteArrayOutputStream;
import java.util.Optional;
import java.util.UUID;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipEntry;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrganizationDataExportServiceTest {

    @Mock
    private TenantService tenantService;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private UserRepository userRepository;
    @Mock
    private OrganizationRepository organizationRepository;
    @Mock
    private BranchRepository branchRepository;
    @Mock
    private DepartmentRepository departmentRepository;
    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private LeaveRepository leaveRepository;
    @Mock
    private LeaveBalanceEntryRepository leaveBalanceEntryRepository;
    @Mock
    private AttendanceRepository attendanceRepository;
    @Mock
    private AttendanceCorrectionRepository attendanceCorrectionRepository;
    @Mock
    private ShiftAssignmentRepository shiftAssignmentRepository;
    @Mock
    private PayrollRepository payrollRepository;
    @Mock
    private PayrollPeriodRepository payrollPeriodRepository;
    @Mock
    private DocumentRepository documentRepository;
    @Mock
    private FileStorageService fileStorageService;

    @InjectMocks
    private OrganizationDataExportService exportService;

    @Test
    void writeExport_shouldCreateTenantArchiveForOwner() throws Exception {
        UUID organizationId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Organization organization = org.mockito.Mockito.mock(Organization.class);
        User user = org.mockito.Mockito.mock(User.class);
        when(tenantService.getRole()).thenReturn(UserRole.ADMIN);
        when(tenantService.getUserId()).thenReturn(userId);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(userRepository.findByIdAndOrganization_Id(userId, organizationId)).thenReturn(Optional.of(user));
        when(user.getOrganizationOwner()).thenReturn(true);
        when(organizationRepository.findById(organizationId)).thenReturn(Optional.of(organization));
        when(organization.getId()).thenReturn(organizationId);
        when(organization.getName()).thenReturn(" \t=1+1");
        when(organization.getEmail()).thenReturn("owner@example.com");
        when(organization.getPhone()).thenReturn("5550000000");
        when(organization.getTimezone()).thenReturn("Europe/Istanbul");
        when(organization.getCurrency()).thenReturn("TRY");
        when(organization.getStatus()).thenReturn(null);
        when(branchRepository.findAllByOrganizationId(eq(organizationId), any(Pageable.class))).thenReturn(Page.empty());
        when(departmentRepository.findAllByOrganizationId(eq(organizationId), any(Pageable.class))).thenReturn(Page.empty());
        when(userRepository.findAllByOrganization_Id(eq(organizationId), any(Pageable.class))).thenReturn(Page.empty());
        when(employeeRepository.findAllByOrganizationId(eq(organizationId), any(Pageable.class))).thenReturn(Page.empty());
        when(leaveRepository.findAllByEmployeeOrganizationId(eq(organizationId), any(Pageable.class))).thenReturn(Page.empty());
        when(leaveBalanceEntryRepository.findAllByOrganization_Id(eq(organizationId), any(Pageable.class))).thenReturn(Page.empty());
        when(attendanceRepository.findAllByEmployeeOrganizationId(eq(organizationId), any(Pageable.class))).thenReturn(Page.empty());
        when(attendanceCorrectionRepository.findAllByOrganization_Id(eq(organizationId), any(Pageable.class))).thenReturn(Page.empty());
        when(shiftAssignmentRepository.findAllByOrganization_Id(eq(organizationId), any(Pageable.class))).thenReturn(Page.empty());
        when(payrollRepository.findAllByEmployeeOrganizationId(eq(organizationId), any(Pageable.class))).thenReturn(Page.empty());
        when(payrollPeriodRepository.findAllByOrganization_Id(eq(organizationId), any(Pageable.class))).thenReturn(Page.empty());
        when(documentRepository.findAllByOrganizationId(eq(organizationId), any(Pageable.class))).thenReturn(Page.empty());

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        exportService.writeExport(output);

        List<String> entries = new ArrayList<>();
        String employeeCsv = null;
        String organizationCsv = null;
        String payrollCsv = null;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(output.toByteArray()), StandardCharsets.UTF_8)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                entries.add(entry.getName());
                if (entry.getName().equals("organization.csv")) {
                    organizationCsv = new String(zip.readAllBytes(), StandardCharsets.UTF_8);
                }
                if (entry.getName().equals("employees.csv")) {
                    employeeCsv = new String(zip.readAllBytes(), StandardCharsets.UTF_8);
                }
                if (entry.getName().equals("payroll.csv")) {
                    payrollCsv = new String(zip.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
        }

        assertTrue(entries.containsAll(List.of(
                "organization.csv", "branches.csv", "departments.csv", "users.csv", "employees.csv", "leaves.csv", "leave-balance-ledger.csv",
                "attendance.csv", "attendance-corrections.csv", "shifts.csv", "payroll.csv",
                "payroll-periods.csv", "documents.csv", "export-metadata.csv")));
        assertTrue(organizationCsv != null && organizationCsv.contains("\"' \t=1+1\""));
        assertTrue(employeeCsv != null && employeeCsv.startsWith("\"employee_id\",\"first_name\","));
        assertTrue(payrollCsv != null && payrollCsv.contains("\"employee_sgk\"") && payrollCsv.contains("\"employer_total_cost\""));
        verify(branchRepository).findAllByOrganizationId(eq(organizationId), any(Pageable.class));
        verify(departmentRepository).findAllByOrganizationId(eq(organizationId), any(Pageable.class));
        verify(userRepository).findAllByOrganization_Id(eq(organizationId), any(Pageable.class));
        verify(employeeRepository).findAllByOrganizationId(eq(organizationId), any(Pageable.class));
        verify(leaveRepository).findAllByEmployeeOrganizationId(eq(organizationId), any(Pageable.class));
        verify(leaveBalanceEntryRepository).findAllByOrganization_Id(eq(organizationId), any(Pageable.class));
        verify(attendanceRepository).findAllByEmployeeOrganizationId(eq(organizationId), any(Pageable.class));
        verify(attendanceCorrectionRepository).findAllByOrganization_Id(eq(organizationId), any(Pageable.class));
        verify(shiftAssignmentRepository).findAllByOrganization_Id(eq(organizationId), any(Pageable.class));
        verify(payrollRepository).findAllByEmployeeOrganizationId(eq(organizationId), any(Pageable.class));
        verify(payrollPeriodRepository).findAllByOrganization_Id(eq(organizationId), any(Pageable.class));
        verify(documentRepository, atLeastOnce()).findAllByOrganizationId(eq(organizationId), any(Pageable.class));
        verify(fileStorageService, never()).load(any());
    }

    @Test
    void writeExport_shouldRejectAdminWhoIsNotOrganizationOwner() {
        UUID organizationId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        User user = org.mockito.Mockito.mock(User.class);
        when(tenantService.getRole()).thenReturn(UserRole.ADMIN);
        when(tenantService.getUserId()).thenReturn(userId);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(userRepository.findByIdAndOrganization_Id(userId, organizationId)).thenReturn(Optional.of(user));
        when(user.getOrganizationOwner()).thenReturn(false);

        assertThrows(AccessDeniedException.class,
                () -> exportService.writeExport(new ByteArrayOutputStream()));
        verify(organizationRepository, never()).findById(any());
    }
}
