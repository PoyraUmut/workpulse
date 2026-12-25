package com.workpulse.shift.service.impl;

import com.workpulse.audit.service.AuditLogService;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.leave.repository.LeaveRepository;
import com.workpulse.organization.entity.Organization;
import com.workpulse.shift.dto.request.UpdateShiftAssignmentRequest;
import com.workpulse.shift.entity.Shift;
import com.workpulse.shift.entity.ShiftAssignment;
import com.workpulse.shift.repository.ShiftAssignmentRepository;
import com.workpulse.shift.repository.ShiftRepository;
import com.workpulse.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShiftAssignmentMaintenanceServiceImplTest {
    @Mock ShiftAssignmentRepository shiftAssignmentRepository;
    @Mock ShiftRepository shiftRepository;
    @Mock EmployeeRepository employeeRepository;
    @Mock UserRepository userRepository;
    @Mock LeaveRepository leaveRepository;
    @Mock NotificationService notificationService;
    @Mock TenantService tenantService;
    @Mock AuditLogService auditLogService;
    @Mock Employee employee;
    @Mock Shift shift;
    @Mock Organization organization;
    @InjectMocks ShiftAssignmentServiceImpl shiftAssignmentService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(shiftAssignmentService, "leaveRepository", leaveRepository);
    }

    @Test
    void update_shouldDeactivateOldRecordAndCreateReplacement() {
        UUID organizationId = UUID.randomUUID();
        UUID assignmentId = UUID.randomUUID();
        UUID shiftId = UUID.randomUUID();
        LocalDateTime originalStart = LocalDate.now().plusDays(2).atTime(10, 0);
        ShiftAssignment existing = assignment(originalStart);
        ReflectionTestUtils.setField(existing, "id", assignmentId);

        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(tenantService.getRole()).thenReturn(UserRole.ADMIN);
        when(shiftAssignmentRepository.findByIdAndOrganization_Id(assignmentId, organizationId))
                .thenReturn(Optional.of(existing));
        when(shiftRepository.findByIdAndOrganization_Id(shiftId, organizationId))
                .thenReturn(Optional.of(shift));
        when(shift.getActive()).thenReturn(true);
        when(shift.getId()).thenReturn(shiftId);
        when(shift.getName()).thenReturn("Updated");
        when(shift.getBreakMinutes()).thenReturn(30);
        when(shift.getStartTime()).thenReturn(LocalTime.of(9, 0));
        when(shift.getEndTime()).thenReturn(LocalTime.of(17, 0));
        when(employee.getId()).thenReturn(UUID.randomUUID());
        when(employee.getFullName()).thenReturn("Ada Lovelace");
        when(shiftAssignmentRepository.existsOverlappingAssignmentExcludingId(
                assignmentId, employee.getId(), organizationId,
                originalStart.toLocalDate().atTime(9, 0), originalStart.toLocalDate().atTime(17, 0)
        )).thenReturn(false);
        when(shiftAssignmentRepository.saveAndFlush(any(ShiftAssignment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = shiftAssignmentService.update(
                assignmentId,
                new UpdateShiftAssignmentRequest(shiftId, originalStart.plusHours(1), originalStart.plusHours(9))
        );

        assertFalse(existing.getActive());
        assertEquals(originalStart.toLocalDate().atTime(9, 0), response.startAt());
        assertEquals(originalStart.toLocalDate().atTime(17, 0), response.endAt());
        assertEquals("Updated", response.shiftName());
        verify(shiftAssignmentRepository, times(2)).saveAndFlush(any(ShiftAssignment.class));
        verify(auditLogService, times(2)).log(any(), any(), any(), any());
    }

    @Test
    void update_shouldRejectOverlappingReplacementWithoutChangingOriginal() {
        UUID organizationId = UUID.randomUUID();
        UUID assignmentId = UUID.randomUUID();
        UUID shiftId = UUID.randomUUID();
        LocalDateTime originalStart = LocalDateTime.now().plusDays(2);
        ShiftAssignment existing = assignment(originalStart);
        ReflectionTestUtils.setField(existing, "id", assignmentId);

        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(tenantService.getRole()).thenReturn(UserRole.ADMIN);
        when(shiftAssignmentRepository.findByIdAndOrganization_Id(assignmentId, organizationId))
                .thenReturn(Optional.of(existing));
        when(shiftRepository.findByIdAndOrganization_Id(shiftId, organizationId))
                .thenReturn(Optional.of(shift));
        when(shift.getActive()).thenReturn(true);
        when(shift.getStartTime()).thenReturn(LocalTime.of(9, 0));
        when(shift.getEndTime()).thenReturn(LocalTime.of(17, 0));
        when(employee.getId()).thenReturn(UUID.randomUUID());
        when(shiftAssignmentRepository.existsOverlappingAssignmentExcludingId(
                eq(assignmentId), any(), eq(organizationId), any(), any()
        )).thenReturn(true);

        assertThrows(
                BusinessException.class,
                () -> shiftAssignmentService.update(
                        assignmentId,
                        new UpdateShiftAssignmentRequest(shiftId, originalStart.plusHours(1), originalStart.plusHours(9))
                )
        );

        assertEquals(true, existing.getActive());
        verify(shiftAssignmentRepository, never()).save(any());
    }

    @Test
    void cancel_shouldDeactivateFutureAssignmentAndKeepRecord() {
        UUID organizationId = UUID.randomUUID();
        UUID assignmentId = UUID.randomUUID();
        ShiftAssignment existing = assignment(LocalDateTime.now().plusDays(1));

        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(tenantService.getRole()).thenReturn(UserRole.ADMIN);
        when(shiftAssignmentRepository.findByIdAndOrganization_Id(assignmentId, organizationId))
                .thenReturn(Optional.of(existing));
        when(shiftAssignmentRepository.save(existing)).thenReturn(existing);

        shiftAssignmentService.cancel(assignmentId);

        assertFalse(existing.getActive());
        verify(shiftAssignmentRepository).save(existing);
        verify(auditLogService).log(any(), any(), any(), eq("Future shift assignment cancelled."));
    }

    private ShiftAssignment assignment(LocalDateTime startAt) {
        ShiftAssignment assignment = new ShiftAssignment();
        assignment.setEmployee(employee);
        assignment.setShift(shift);
        assignment.setOrganization(organization);
        assignment.setStartAt(startAt);
        assignment.setEndAt(startAt.plusHours(8));
        assignment.setActive(true);
        return assignment;
    }
}
