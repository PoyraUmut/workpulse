package com.workpulse.attendance.service.impl;

import com.workpulse.attendance.dto.request.RecoverAttendanceRequest;
import com.workpulse.attendance.dto.response.AttendanceResponse;
import com.workpulse.attendance.entity.Attendance;
import com.workpulse.attendance.enums.AttendanceStatus;
import com.workpulse.attendance.enums.OvertimeApprovalStatus;
import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.shift.repository.ShiftAssignmentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceRecoveryServiceImplTest {
    @Mock AttendanceRepository attendanceRepository;
    @Mock EmployeeRepository employeeRepository;
    @Mock UserRepository userRepository;
    @Mock TenantService tenantService;
    @Mock AuditLogService auditLogService;
    @Mock ShiftAssignmentRepository shiftAssignmentRepository;
    @InjectMocks AttendanceServiceImpl attendanceService;

    @Test
    void recoverOpenAttendance_shouldCloseAbandonedBreakAndRecalculateWorkingTime() {
        UUID organizationId = UUID.randomUUID();
        UUID attendanceId = UUID.randomUUID();
        Employee employee = mock(Employee.class);
        when(employee.getId()).thenReturn(UUID.randomUUID());
        when(employee.getFirstName()).thenReturn("Ada");
        when(employee.getLastName()).thenReturn("Lovelace");

        LocalDateTime checkIn = LocalDateTime.now().minusHours(10);
        LocalDateTime breakStartedAt = checkIn.plusHours(3);
        LocalDateTime breakEndedAt = checkIn.plusHours(3).plusMinutes(30);
        LocalDateTime checkOutAt = checkIn.plusHours(9);

        Attendance attendance = new Attendance();
        attendance.setEmployee(employee);
        attendance.setWorkDate(checkIn.toLocalDate());
        attendance.setCheckIn(checkIn);
        attendance.setScheduledStartAt(checkIn);
        attendance.setScheduledEndAt(checkIn.plusHours(8));
        attendance.setScheduledBreakMinutes(30);
        attendance.setBreakStartedAt(breakStartedAt);
        attendance.setActualBreakMinutes(15);
        attendance.setStatus(AttendanceStatus.PRESENT);

        when(tenantService.getRole()).thenReturn(UserRole.ADMIN);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(attendanceRepository.findByIdAndEmployeeOrganizationId(attendanceId, organizationId))
                .thenReturn(Optional.of(attendance));
        when(attendanceRepository.save(attendance)).thenReturn(attendance);

        AttendanceResponse response = attendanceService.recoverOpenAttendance(
                attendanceId,
                new RecoverAttendanceRequest(checkOutAt, breakEndedAt)
        );

        assertEquals(510, response.workingMinutes());
        assertEquals(45, response.actualBreakMinutes());
        assertEquals(60, response.overtimeMinutes());
        assertEquals(OvertimeApprovalStatus.PENDING, response.overtimeApprovalStatus());
        assertEquals(checkOutAt, response.checkOut());
        verify(attendanceRepository).save(attendance);
        verify(auditLogService).log(
                eq(AuditModule.ATTENDANCE),
                eq(AuditAction.CHECK_OUT),
                eq(attendanceId),
                org.mockito.ArgumentMatchers.contains("Open attendance recovered.")
        );
    }

    @Test
    void recoverOpenAttendance_shouldRejectWhenActiveBreakEndIsMissing() {
        UUID organizationId = UUID.randomUUID();
        UUID attendanceId = UUID.randomUUID();
        LocalDateTime checkIn = LocalDateTime.now().minusHours(4);
        Attendance attendance = new Attendance();
        attendance.setCheckIn(checkIn);
        attendance.setBreakStartedAt(checkIn.plusHours(2));

        when(tenantService.getRole()).thenReturn(UserRole.ADMIN);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(attendanceRepository.findByIdAndEmployeeOrganizationId(attendanceId, organizationId))
                .thenReturn(Optional.of(attendance));

        assertThrows(
                BusinessException.class,
                () -> attendanceService.recoverOpenAttendance(
                        attendanceId,
                        new RecoverAttendanceRequest(LocalDateTime.now(), null)
                )
        );

        verify(attendanceRepository, never()).save(any());
        verifyNoInteractions(auditLogService);
    }

    @Test
    void recoverOpenAttendance_shouldRejectCheckoutBeyond24Hours() {
        UUID organizationId = UUID.randomUUID();
        UUID attendanceId = UUID.randomUUID();
        LocalDateTime checkIn = LocalDateTime.now().minusHours(26);
        Attendance attendance = new Attendance();
        attendance.setCheckIn(checkIn);

        when(tenantService.getRole()).thenReturn(UserRole.ADMIN);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(attendanceRepository.findByIdAndEmployeeOrganizationId(attendanceId, organizationId))
                .thenReturn(Optional.of(attendance));

        assertThrows(
                BusinessException.class,
                () -> attendanceService.recoverOpenAttendance(
                        attendanceId,
                        new RecoverAttendanceRequest(LocalDateTime.now(), null)
                )
        );

        verify(attendanceRepository, never()).save(any());
    }
}
