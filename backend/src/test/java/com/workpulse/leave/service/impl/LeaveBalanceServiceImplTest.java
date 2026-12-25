package com.workpulse.leave.service.impl;

import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.leave.entity.LeaveBalanceEntry;
import com.workpulse.leave.entity.LeaveRequest;
import com.workpulse.leave.enums.LeaveLedgerEntryType;
import com.workpulse.leave.enums.LeaveType;
import com.workpulse.leave.repository.LeaveBalanceEntryRepository;
import com.workpulse.organization.entity.Organization;
import com.workpulse.organizationSettings.repository.OrganizationSettingsRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LeaveBalanceServiceImplTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private LeaveBalanceEntryRepository entryRepository;

    @Mock
    private OrganizationSettingsRepository settingsRepository;

    @InjectMocks
    private LeaveBalanceServiceImpl leaveBalanceService;

    @Test
    void recordUsage_shouldLockEmployeeBeforeReadingAndUpdatingAnnualBalance() {
        UUID employeeId = UUID.randomUUID();
        UUID organizationId = UUID.randomUUID();
        UUID leaveId = UUID.randomUUID();
        Employee employee = employee(employeeId, organizationId);
        LeaveRequest leave = mock(LeaveRequest.class);
        LeaveBalanceEntry allocation = mock(LeaveBalanceEntry.class);
        LocalDate leaveDate = LocalDate.of(2026, 5, 12);

        when(leave.getEmployee()).thenReturn(employee);
        when(leave.getId()).thenReturn(leaveId);
        when(leave.getLeaveType()).thenReturn(LeaveType.ANNUAL);
        when(leave.getStartDate()).thenReturn(leaveDate);
        when(leave.getEndDate()).thenReturn(leaveDate);
        when(leave.getTotalDays()).thenReturn(2);
        when(employeeRepository.findByIdAndOrganizationIdForUpdate(employeeId, organizationId))
                .thenReturn(Optional.of(employee));
        when(entryRepository.existsByEmployee_IdAndLeaveYearAndEntryTypeAndLeaveRequestIsNull(
                employeeId, 2026, LeaveLedgerEntryType.ALLOCATION)).thenReturn(true);
        when(allocation.getEntryType()).thenReturn(LeaveLedgerEntryType.ALLOCATION);
        when(allocation.getDaysDelta()).thenReturn(5);
        when(entryRepository.findAllByEmployee_IdAndLeaveYearAndOrganization_Id(
                employeeId, 2026, organizationId)).thenReturn(List.of(allocation));
        when(entryRepository.existsByLeaveRequest_IdAndEntryTypeAndLeaveYear(
                leaveId, LeaveLedgerEntryType.USAGE, 2026)).thenReturn(false);

        leaveBalanceService.recordUsage(leave);

        InOrder order = inOrder(employeeRepository, entryRepository);
        order.verify(employeeRepository).findByIdAndOrganizationIdForUpdate(employeeId, organizationId);
        order.verify(entryRepository).existsByEmployee_IdAndLeaveYearAndEntryTypeAndLeaveRequestIsNull(
                employeeId, 2026, LeaveLedgerEntryType.ALLOCATION);
        order.verify(entryRepository).findAllByEmployee_IdAndLeaveYearAndOrganization_Id(
                employeeId, 2026, organizationId);
        order.verify(entryRepository).existsByLeaveRequest_IdAndEntryTypeAndLeaveYear(
                leaveId, LeaveLedgerEntryType.USAGE, 2026);
        verify(entryRepository).save(any(LeaveBalanceEntry.class));
    }

    @Test
    void reverseUsage_shouldLockEmployeeBeforeCheckingAndRestoringAnnualBalance() {
        UUID employeeId = UUID.randomUUID();
        UUID organizationId = UUID.randomUUID();
        UUID leaveId = UUID.randomUUID();
        Employee employee = employee(employeeId, organizationId);
        LeaveRequest leave = mock(LeaveRequest.class);

        when(leave.getEmployee()).thenReturn(employee);
        when(leave.getId()).thenReturn(leaveId);
        when(leave.getLeaveType()).thenReturn(LeaveType.ANNUAL);
        when(leave.getStartDate()).thenReturn(LocalDate.of(2026, 5, 12));
        when(leave.getTotalDays()).thenReturn(2);
        when(employeeRepository.findByIdAndOrganizationIdForUpdate(employeeId, organizationId))
                .thenReturn(Optional.of(employee));
        when(entryRepository.existsByLeaveRequest_IdAndEntryTypeAndLeaveYear(
                leaveId, LeaveLedgerEntryType.USAGE, 2026)).thenReturn(true);
        when(entryRepository.existsByLeaveRequest_IdAndEntryTypeAndLeaveYear(
                leaveId, LeaveLedgerEntryType.REVERSAL, 2026)).thenReturn(false);

        leaveBalanceService.reverseUsage(leave);

        InOrder order = inOrder(employeeRepository, entryRepository);
        order.verify(employeeRepository).findByIdAndOrganizationIdForUpdate(employeeId, organizationId);
        order.verify(entryRepository).existsByLeaveRequest_IdAndEntryTypeAndLeaveYear(
                leaveId, LeaveLedgerEntryType.USAGE, 2026);
        order.verify(entryRepository).existsByLeaveRequest_IdAndEntryTypeAndLeaveYear(
                leaveId, LeaveLedgerEntryType.REVERSAL, 2026);
        verify(entryRepository).save(any(LeaveBalanceEntry.class));
    }

    private Employee employee(UUID employeeId, UUID organizationId) {
        Employee employee = mock(Employee.class);
        Organization organization = mock(Organization.class);
        when(employee.getId()).thenReturn(employeeId);
        when(employee.getOrganization()).thenReturn(organization);
        when(organization.getId()).thenReturn(organizationId);
        return employee;
    }
}
