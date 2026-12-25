package com.workpulse.shift.service.impl;

import com.workpulse.audit.service.AuditLogService;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.entity.User;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.organization.entity.Organization;
import com.workpulse.notification.dto.request.CreateNotificationRequest;
import com.workpulse.notification.enums.NotificationType;
import com.workpulse.notification.service.NotificationService;
import com.workpulse.shift.dto.request.CreateShiftAssignmentRequest;
import com.workpulse.shift.entity.Shift;
import com.workpulse.shift.entity.ShiftAssignment;
import com.workpulse.shift.repository.ShiftAssignmentRepository;
import com.workpulse.shift.repository.ShiftRepository;
import com.workpulse.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import com.workpulse.leave.repository.LeaveRepository;
import com.workpulse.leave.enums.LeaveStatus;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import com.workpulse.common.exception.ResourceNotFoundException;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShiftAssignmentServiceImplTest {

    @Mock ShiftAssignmentRepository shiftAssignmentRepository;
    @Mock ShiftRepository shiftRepository;
    @Mock EmployeeRepository employeeRepository;
    @Mock UserRepository userRepository;
    @Mock TenantService tenantService;
    @Mock AuditLogService auditLogService;
    @Mock NotificationService notificationService;
    @Mock LeaveRepository leaveRepository;
    @Mock Employee employee;
    @Mock Shift shift;
    @Mock Organization organization;
    @InjectMocks ShiftAssignmentServiceImpl shiftAssignmentService;

    private UUID organizationId;
    private UUID employeeId;
    private UUID shiftId;

    @BeforeEach
    void setUp() {
        organizationId = UUID.randomUUID();
        employeeId = UUID.randomUUID();
        shiftId = UUID.randomUUID();
        lenient().when(tenantService.getOrganizationId()).thenReturn(organizationId);
        lenient().when(tenantService.getRole()).thenReturn(UserRole.ADMIN);
        lenient().when(tenantService.getCurrentOrganization()).thenReturn(organization);
        lenient().when(employeeRepository.findByIdAndOrganizationId(employeeId, organizationId))
                .thenReturn(java.util.Optional.of(employee));
        lenient().when(employee.getId()).thenReturn(employeeId);
        lenient().when(employee.getStatus()).thenReturn(EmployeeStatus.ACTIVE);
        lenient().when(employee.getFullName()).thenReturn("Ada Lovelace");
        lenient().when(shiftRepository.findByIdAndOrganization_Id(shiftId, organizationId))
                .thenReturn(java.util.Optional.of(shift));
        lenient().when(shift.getActive()).thenReturn(true);
        lenient().when(shift.getId()).thenReturn(shiftId);
        lenient().when(shift.getName()).thenReturn("Morning");
        lenient().when(shift.getBreakMinutes()).thenReturn(30);
        lenient().when(shift.getStartTime()).thenReturn(LocalTime.of(9, 0));
        lenient().when(shift.getEndTime()).thenReturn(LocalTime.of(17, 0));
        lenient().when(shiftAssignmentRepository.saveAllAndFlush(anyList())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void assign_shouldCreateSingleOvernightAssignment() {
        LocalDate shiftDate = LocalDate.now().plusDays(1);
        LocalDateTime requestStart = shiftDate.atTime(7, 0);
        LocalDateTime requestEnd = shiftDate.atTime(15, 0);
        LocalDateTime start = shiftDate.atTime(22, 0);
        when(shift.getStartTime()).thenReturn(LocalTime.of(22, 0));
        when(shift.getEndTime()).thenReturn(LocalTime.of(6, 0));
        LocalDateTime end = shiftDate.plusDays(1).atTime(6, 0);
        when(shiftAssignmentRepository.existsOverlappingAssignment(employeeId, organizationId, start, end))
                .thenReturn(false);
        var assignedUser = mock(com.workpulse.auth.entity.User.class);
        var assignedUserId = UUID.randomUUID();
        when(userRepository.findByEmployee_IdAndOrganization_Id(employeeId, organizationId))
                .thenReturn(java.util.Optional.of(assignedUser));
        when(assignedUser.getId()).thenReturn(assignedUserId);

        var result = shiftAssignmentService.assign(
                new CreateShiftAssignmentRequest(employeeId, shiftId, requestStart, requestEnd, Set.of(), null, null)
        );

        assertEquals(1, result.size());
        assertEquals(start, result.get(0).startAt());
        assertEquals(end, result.get(0).endAt());
        verify(shiftAssignmentRepository).saveAllAndFlush(anyList());
        verify(notificationService).create(new CreateNotificationRequest(
                "Yeni vardiya ataması",
                "Morning vardiyası 1 tarih için planlandı. İlk vardiya: " + start,
                NotificationType.SHIFT,
                assignedUserId
        ));
    }

    @Test
    void assign_shouldCreateWeeklyOccurrencesUntilRequestedDate() {
        LocalDateTime start = LocalDate.now().with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY)).plusWeeks(1).atTime(9, 0);
        LocalDateTime end = start.toLocalDate().atTime(17, 0);
        when(shiftAssignmentRepository.existsOverlappingAssignment(
                eq(employeeId), eq(organizationId), any(), any()
        )).thenReturn(false);

        var result = shiftAssignmentService.assign(
                new CreateShiftAssignmentRequest(
                        employeeId, shiftId, start, end,
                        Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
                        start.toLocalDate().plusDays(9), null
                )
        );

        assertEquals(4, result.size());
        verify(shiftAssignmentRepository, times(4)).existsOverlappingAssignment(
                eq(employeeId), eq(organizationId), any(), any()
        );
        verify(shiftAssignmentRepository).saveAllAndFlush(anyList());
    }

    @Test
    void assign_shouldRejectOverlappingAssignmentsWithoutSavingAny() {
        LocalDateTime start = LocalDate.now().plusDays(1).atTime(9, 0);
        LocalDateTime end = start.toLocalDate().atTime(17, 0);
        when(shiftAssignmentRepository.existsOverlappingAssignment(employeeId, organizationId, start, end))
                .thenReturn(true);

        assertThrows(BusinessException.class, () -> shiftAssignmentService.assign(
                new CreateShiftAssignmentRequest(employeeId, shiftId, start, end, Set.of(), null, null)
        ));

        verify(shiftAssignmentRepository, never()).saveAllAndFlush(anyList());
        verifyNoInteractions(auditLogService);
    }


    @Test
    void assign_shouldCreateMonthlyOccurrences() {
        LocalDate firstDate = java.time.YearMonth.from(LocalDate.now().plusMonths(1)).atDay(15);
        LocalDateTime start = firstDate.atTime(9, 0);
        LocalDateTime end = firstDate.atTime(17, 0);
        when(shiftAssignmentRepository.existsOverlappingAssignment(
                eq(employeeId), eq(organizationId), any(), any()
        )).thenReturn(false);

        var result = shiftAssignmentService.assign(
                new CreateShiftAssignmentRequest(
                        employeeId, shiftId, start, end, Set.of(), firstDate.plusMonths(2), 15
                )
        );

        assertEquals(3, result.size());
        verify(shiftAssignmentRepository, times(3)).existsOverlappingAssignment(
                eq(employeeId), eq(organizationId), any(), any()
        );
    }

    @Test
    void assign_shouldRejectApprovedLeaveConflict() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalDateTime start = date.atTime(9, 0);
        LocalDateTime end = date.atTime(17, 0);
        when(leaveRepository.existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                employeeId, List.of(LeaveStatus.APPROVED), date, date
        )).thenReturn(true);

        assertThrows(BusinessException.class, () -> shiftAssignmentService.assign(
                new CreateShiftAssignmentRequest(employeeId, shiftId, start, end, Set.of(), null, null)
        ));

        verify(shiftAssignmentRepository, never()).saveAllAndFlush(anyList());
    }

    @Test
    void assign_shouldRejectDurationLongerThanOneDay() {
        LocalDateTime start = LocalDate.now().plusDays(1).atTime(9, 0);
        LocalDateTime end = start.plusHours(8);

        assertThrows(BusinessException.class, () -> shiftAssignmentService.assign(
                new CreateShiftAssignmentRequest(employeeId, shiftId, start, end, Set.of(DayOfWeek.MONDAY), start.toLocalDate().plusDays(91), null)
        ));

        verifyNoInteractions(shiftAssignmentRepository, auditLogService);
    }
}