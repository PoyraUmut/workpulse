package com.workpulse.attendance.service.impl;

import com.workpulse.attendance.dto.request.CreateAttendanceCorrectionRequest;
import com.workpulse.attendance.entity.Attendance;
import com.workpulse.attendance.entity.AttendanceCorrectionRequest;
import com.workpulse.attendance.enums.AttendanceCorrectionStatus;
import com.workpulse.attendance.enums.OvertimeApprovalStatus;
import com.workpulse.attendance.repository.AttendanceCorrectionRepository;
import com.workpulse.attendance.repository.AttendanceRepository;
import com.workpulse.auth.entity.User;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.entity.Employee;
import com.workpulse.organization.entity.Organization;
import com.workpulse.notification.dto.request.CreateNotificationRequest;
import com.workpulse.notification.enums.NotificationType;
import com.workpulse.notification.service.NotificationService;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceCorrectionServiceImplTest {

    @Mock AttendanceCorrectionRepository correctionRepository;
    @Mock AttendanceRepository attendanceRepository;
    @Mock UserRepository userRepository;
    @Mock TenantService tenantService;
    @Mock AuditLogService auditLogService;
    @Mock NotificationService notificationService;
    @InjectMocks AttendanceCorrectionServiceImpl correctionService;

    @Test
    void submit_shouldCreateRequestForOwnCompletedAttendance() {
        UUID organizationId=UUID.randomUUID(),userId=UUID.randomUUID(),employeeId=UUID.randomUUID(),attendanceId=UUID.randomUUID();
        Employee employee=employee(employeeId);
        User user=mock(User.class);
        Attendance attendance=mock(Attendance.class);
        Organization organization=mock(Organization.class);
        LocalDateTime checkIn=LocalDateTime.now().minusDays(1).withHour(8).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime checkOut=checkIn.plusHours(8);
        when(tenantService.getUserId()).thenReturn(userId);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(tenantService.getCurrentOrganization()).thenReturn(organization);
        when(userRepository.findByIdAndOrganization_Id(userId,organizationId)).thenReturn(Optional.of(user));
        when(user.getEmployee()).thenReturn(employee);
        when(attendanceRepository.findByIdAndEmployeeOrganizationId(attendanceId,organizationId)).thenReturn(Optional.of(attendance));
        when(attendance.getId()).thenReturn(attendanceId);
        when(attendance.getEmployee()).thenReturn(employee);
        when(attendance.getWorkDate()).thenReturn(checkIn.toLocalDate());
        when(attendance.getCheckOut()).thenReturn(checkOut);
        when(attendance.getBreakStartedAt()).thenReturn(null);
        when(attendance.getCheckIn()).thenReturn(checkIn);
        when(correctionRepository.existsByAttendanceAndStatus(attendanceId,AttendanceCorrectionStatus.PENDING)).thenReturn(false);
        when(correctionRepository.save(any(AttendanceCorrectionRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response=correctionService.submit(new CreateAttendanceCorrectionRequest(
                attendanceId,checkIn.plusMinutes(5),checkOut.plusMinutes(5),"Terminal clock issue"
        ));

        assertEquals(AttendanceCorrectionStatus.PENDING,response.status());
        assertEquals("Terminal clock issue",response.reason());
        verify(auditLogService).log(eq(AuditModule.ATTENDANCE),eq(AuditAction.SUBMIT),any(),eq("Attendance correction requested."));
    }

    @Test
    void submit_shouldRejectCorrectionLongerThanTwentyFourHours() {
        LocalDateTime checkIn=LocalDateTime.of(2026,12,24,8,0);
        assertThrows(BusinessException.class,()->correctionService.submit(
                new CreateAttendanceCorrectionRequest(
                        UUID.randomUUID(),checkIn,checkIn.plusHours(24).plusMinutes(1),"Incorrect record"
                )
        ));
        verifyNoInteractions(userRepository,attendanceRepository,correctionRepository,auditLogService);
    }

    @Test
    void approve_shouldApplyCorrectedTimesAndRecalculateNetMinutes() {
        UUID organizationId=UUID.randomUUID(),userId=UUID.randomUUID(),employeeId=UUID.randomUUID(),requestId=UUID.randomUUID(),attendanceId=UUID.randomUUID();
        Employee employee=employee(employeeId);
        Attendance attendance=mock(Attendance.class);
        AttendanceCorrectionRequest correction=mock(AttendanceCorrectionRequest.class);
        User employeeUser=mock(User.class);
        UUID employeeUserId=UUID.randomUUID();
        when(userRepository.findByEmployee_IdAndOrganization_Id(employeeId,organizationId)).thenReturn(Optional.of(employeeUser));
        when(employeeUser.getId()).thenReturn(employeeUserId);
        LocalDateTime requestedCheckIn=LocalDateTime.of(2026,12,24,9,0);
        LocalDateTime requestedCheckOut=requestedCheckIn.plusHours(9);
        when(tenantService.getRole()).thenReturn(UserRole.ADMIN);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(tenantService.getUserId()).thenReturn(userId);
        when(correctionRepository.findByIdAndOrganization(requestId,organizationId)).thenReturn(Optional.of(correction));
        when(correction.getId()).thenReturn(requestId);
        when(correction.getStatus()).thenReturn(AttendanceCorrectionStatus.PENDING);
        when(correction.getAttendance()).thenReturn(attendance);
        when(correction.getEmployee()).thenReturn(employee);
        when(correction.getRequestedCheckIn()).thenReturn(requestedCheckIn);
        when(correction.getRequestedCheckOut()).thenReturn(requestedCheckOut);
        when(attendance.getActualBreakMinutes()).thenReturn(60);
        when(attendance.getScheduledStartAt()).thenReturn(null);
        when(attendanceRepository.save(attendance)).thenReturn(attendance);
        when(correctionRepository.save(correction)).thenReturn(correction);

        correctionService.approve(requestId,"Reviewed");

        verify(attendance).setCheckIn(requestedCheckIn);
        verify(attendance).checkOut(requestedCheckOut);
        verify(attendance).setWorkingMinutes(480);
        verify(attendance).setOvertimeMinutes(0);
        verify(attendance).setOvertimeApprovalStatus(OvertimeApprovalStatus.NOT_APPLICABLE);
        verify(correction).setStatus(AttendanceCorrectionStatus.APPROVED);
        verify(correction).setDecisionNote("Reviewed");
        verify(auditLogService).log(eq(AuditModule.ATTENDANCE),eq(AuditAction.APPROVE),eq(requestId),eq("Attendance correction approved."));
        verify(notificationService).create(new CreateNotificationRequest(
                "Puantaj düzeltme talebiniz onaylandı",
                "Puantaj kaydınız için düzeltme talebiniz onaylandı.",
                NotificationType.ATTENDANCE,
                employeeUserId
        ));
    }

    @Test
    void approve_shouldRejectManagerOutsideDirectReportScope() {
        UUID organizationId=UUID.randomUUID(),userId=UUID.randomUUID(),managerId=UUID.randomUUID(),otherManagerId=UUID.randomUUID(),employeeId=UUID.randomUUID(),requestId=UUID.randomUUID();
        Employee manager=employee(managerId),otherManager=employee(otherManagerId),employee=employee(employeeId);
        User user=mock(User.class);
        AttendanceCorrectionRequest correction=mock(AttendanceCorrectionRequest.class);
        when(tenantService.getRole()).thenReturn(UserRole.MANAGER);
        when(tenantService.getUserId()).thenReturn(userId);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(userRepository.findByIdAndOrganization_Id(userId,organizationId)).thenReturn(Optional.of(user));
        when(user.getEmployee()).thenReturn(manager);
        when(manager.getIsManager()).thenReturn(true);
        when(correctionRepository.findByIdAndOrganization(requestId,organizationId)).thenReturn(Optional.of(correction));
        when(correction.getStatus()).thenReturn(AttendanceCorrectionStatus.PENDING);
        when(correction.getEmployee()).thenReturn(employee);
        when(employee.getManager()).thenReturn(otherManager);

        assertThrows(ResourceNotFoundException.class,()->correctionService.approve(requestId,null));

        verify(correctionRepository,never()).save(any());
        verifyNoInteractions(auditLogService);
    }

    private Employee employee(UUID id) {
        Employee employee=mock(Employee.class);
        lenient().when(employee.getId()).thenReturn(id);
        lenient().when(employee.getFirstName()).thenReturn("Ada");
        lenient().when(employee.getLastName()).thenReturn("Lovelace");
        return employee;
    }
}