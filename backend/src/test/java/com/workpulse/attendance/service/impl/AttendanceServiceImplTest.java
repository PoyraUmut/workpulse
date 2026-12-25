package com.workpulse.attendance.service.impl;

import com.workpulse.attendance.dto.request.CheckInRequest;
import com.workpulse.attendance.dto.request.CheckOutRequest;
import com.workpulse.attendance.dto.response.AttendanceResponse;
import com.workpulse.attendance.entity.Attendance;
import com.workpulse.attendance.enums.AttendanceStatus;
import com.workpulse.attendance.enums.OvertimeApprovalStatus;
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
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.shift.entity.Shift;
import com.workpulse.shift.entity.ShiftAssignment;
import com.workpulse.shift.repository.ShiftAssignmentRepository;
import com.workpulse.leave.enums.LeaveStatus;
import com.workpulse.leave.repository.LeaveRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceImplTest {
    @Mock AttendanceRepository attendanceRepository;
    @Mock EmployeeRepository employeeRepository;
    @Mock UserRepository userRepository;
    @Mock TenantService tenantService;
    @Mock AuditLogService auditLogService;
    @Mock ShiftAssignmentRepository shiftAssignmentRepository;
    @Mock LeaveRepository leaveRepository;
    @InjectMocks AttendanceServiceImpl attendanceService;

    @Test void checkIn_shouldSaveAuditAndReturnResponse_whenEmployeeHasNotCheckedIn() {
        UUID organizationId=UUID.randomUUID(),employeeId=UUID.randomUUID(),attendanceId=UUID.randomUUID(); Employee employee=employee(employeeId); Attendance saved=attendance(attendanceId,employee,LocalDateTime.now()); when(tenantService.getOrganizationId()).thenReturn(organizationId); when(employeeRepository.findByIdAndOrganizationId(employeeId,organizationId)).thenReturn(Optional.of(employee)); when(attendanceRepository.existsByEmployeeAndWorkDate(eq(employee), any(LocalDate.class))).thenReturn(false); when(attendanceRepository.save(any(Attendance.class))).thenReturn(saved);
        AttendanceResponse response=attendanceService.checkIn(new CheckInRequest(employeeId));
        assertEquals(attendanceId,response.id()); verify(attendanceRepository).save(any(Attendance.class)); verify(auditLogService).log(AuditModule.ATTENDANCE,AuditAction.CHECK_IN,attendanceId,"Employee checked in: ada@test.com");
    }


    @Test void checkIn_shouldCaptureScheduledStartAndLateMinutes_whenShiftAssignmentMatches() {
        UUID organizationId=UUID.randomUUID(),employeeId=UUID.randomUUID();
        Employee employee=employee(employeeId);
        LocalDateTime scheduledStart=LocalDateTime.now().minusMinutes(17);
        LocalDateTime scheduledEnd=scheduledStart.plusHours(8);
        ShiftAssignment assignment=mock(ShiftAssignment.class);
        Shift shift=mock(Shift.class);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(employeeRepository.findByIdAndOrganizationId(employeeId,organizationId)).thenReturn(Optional.of(employee));
        when(attendanceRepository.existsByEmployeeAndWorkDate(eq(employee), any(LocalDate.class))).thenReturn(false);
        when(shiftAssignmentRepository.findMatchingAssignment(eq(employeeId),eq(organizationId),any(LocalDateTime.class))).thenReturn(Optional.of(assignment));
        when(assignment.getStartAt()).thenReturn(scheduledStart);
        when(assignment.getEndAt()).thenReturn(scheduledEnd);
        when(attendanceRepository.save(any(Attendance.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AttendanceResponse response=attendanceService.checkIn(new CheckInRequest(employeeId));

        assertEquals(scheduledStart,response.scheduledStartAt());
        assertEquals(scheduledEnd,response.scheduledEndAt());
        org.junit.jupiter.api.Assertions.assertTrue(response.lateMinutes() >= 16);
        org.junit.jupiter.api.Assertions.assertTrue(response.lateMinutes() <= 18);
    }


    @Test void checkIn_shouldMatchUpcomingShiftForEarlyArrival() {
        UUID organizationId=UUID.randomUUID(),employeeId=UUID.randomUUID();
        Employee employee=employee(employeeId);
        LocalDateTime checkIn=LocalDateTime.now();
        LocalDateTime scheduledStart=checkIn.plusMinutes(35);
        LocalDateTime scheduledEnd=scheduledStart.plusHours(8);
        ShiftAssignment assignment=mock(ShiftAssignment.class);
        Shift shift=mock(Shift.class);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(employeeRepository.findByIdAndOrganizationId(employeeId,organizationId)).thenReturn(Optional.of(employee));
        when(attendanceRepository.existsByEmployeeAndWorkDate(eq(employee), any(LocalDate.class))).thenReturn(false);
        when(shiftAssignmentRepository.findUpcomingAssignment(eq(employeeId),eq(organizationId),any(LocalDateTime.class),any(LocalDateTime.class))).thenReturn(Optional.of(assignment));
        when(assignment.getStartAt()).thenReturn(scheduledStart);
        when(assignment.getEndAt()).thenReturn(scheduledEnd);
        when(attendanceRepository.save(any(Attendance.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AttendanceResponse response=attendanceService.checkIn(new CheckInRequest(employeeId));

        assertEquals(scheduledStart,response.scheduledStartAt());
        assertEquals(0,response.lateMinutes());
    }

    @Test void checkOut_shouldSubtractActualBreakAndCompareNetTimeToScheduledShift() {
        UUID organizationId=UUID.randomUUID(),employeeId=UUID.randomUUID();
        Employee employee=employee(employeeId);
        Attendance attendance=mock(Attendance.class);
        LocalDateTime checkIn=LocalDateTime.now().minusHours(9);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(employeeRepository.findByIdAndOrganizationId(employeeId,organizationId)).thenReturn(Optional.of(employee));
        when(attendanceRepository.findFirstByEmployeeAndCheckOutIsNullOrderByCheckInDesc(employee)).thenReturn(Optional.of(attendance));
        when(attendance.getEmployee()).thenReturn(employee);
        when(attendance.getCheckIn()).thenReturn(checkIn);
        when(attendance.getScheduledStartAt()).thenReturn(checkIn);
        when(attendance.getScheduledEndAt()).thenReturn(checkIn.plusHours(8));
        when(attendance.getScheduledBreakMinutes()).thenReturn(30);
        when(attendance.getActualBreakMinutes()).thenReturn(60);
        when(attendance.getBreakStartedAt()).thenReturn(null);
        when(attendance.isCheckedOut()).thenReturn(false);
        when(attendanceRepository.save(attendance)).thenReturn(attendance);

        attendanceService.checkOut(new CheckOutRequest(employeeId));

        verify(attendance).setWorkingMinutes(480);
        verify(attendance).setOvertimeMinutes(30);
        verify(attendance).setOvertimeApprovalStatus(OvertimeApprovalStatus.PENDING);
    }

    @Test void checkOut_shouldRecordEarlyDepartureAgainstScheduledEnd() {
        UUID organizationId=UUID.randomUUID(),employeeId=UUID.randomUUID(),attendanceId=UUID.randomUUID();
        Employee employee=employee(employeeId);
        LocalDateTime checkIn=LocalDateTime.now().minusHours(7);
        Attendance attendance=attendance(attendanceId,employee,checkIn);
        LocalDateTime scheduledEnd=LocalDateTime.now().plusMinutes(30);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(employeeRepository.findByIdAndOrganizationId(employeeId,organizationId)).thenReturn(Optional.of(employee));
        when(attendanceRepository.findFirstByEmployeeAndCheckOutIsNullOrderByCheckInDesc(employee)).thenReturn(Optional.of(attendance));
        when(attendance.getScheduledStartAt()).thenReturn(checkIn);
        when(attendance.getScheduledEndAt()).thenReturn(scheduledEnd);
        when(attendance.getActualBreakMinutes()).thenReturn(0);
        when(attendanceRepository.save(attendance)).thenReturn(attendance);

        attendanceService.checkOut(new CheckOutRequest(employeeId));

        org.mockito.ArgumentCaptor<Integer> earlyCaptor=org.mockito.ArgumentCaptor.forClass(Integer.class);
        verify(attendance).setEarlyDepartureMinutes(earlyCaptor.capture());
        org.junit.jupiter.api.Assertions.assertTrue(earlyCaptor.getValue() >= 29);
        org.junit.jupiter.api.Assertions.assertTrue(earlyCaptor.getValue() <= 30);
    }

    @Test void checkOut_shouldCalculateOvertimeAgainstScheduledEnd() {
        UUID organizationId=UUID.randomUUID(),employeeId=UUID.randomUUID(),attendanceId=UUID.randomUUID();
        Employee employee=employee(employeeId);
        Attendance attendance=attendance(attendanceId,employee,LocalDateTime.now().minusHours(9));
        LocalDateTime scheduledEnd=LocalDateTime.now().minusMinutes(45);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(employeeRepository.findByIdAndOrganizationId(employeeId,organizationId)).thenReturn(Optional.of(employee));
        when(attendanceRepository.findFirstByEmployeeAndCheckOutIsNullOrderByCheckInDesc(employee)).thenReturn(Optional.of(attendance));
        LocalDateTime scheduledStart=attendance.getCheckIn();
        when(attendance.getScheduledStartAt()).thenReturn(scheduledStart);
        when(attendance.getScheduledEndAt()).thenReturn(scheduledEnd);
        when(attendance.getActualBreakMinutes()).thenReturn(30);
        when(attendanceRepository.save(attendance)).thenReturn(attendance);

        attendanceService.checkOut(new CheckOutRequest(employeeId));

        org.mockito.ArgumentCaptor<Integer> overtimeCaptor=org.mockito.ArgumentCaptor.forClass(Integer.class);
        verify(attendance).setOvertimeMinutes(overtimeCaptor.capture());
        org.junit.jupiter.api.Assertions.assertTrue(overtimeCaptor.getValue() >= 44);
        org.junit.jupiter.api.Assertions.assertTrue(overtimeCaptor.getValue() <= 46);
        verify(attendance).setOvertimeApprovalStatus(OvertimeApprovalStatus.PENDING);
    }

    @Test void checkIn_shouldRejectEmployeeWithApprovedLeaveToday() {
        UUID organizationId=UUID.randomUUID(),employeeId=UUID.randomUUID();
        Employee employee=employee(employeeId);
        LocalDate workDate=LocalDate.now();
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(employeeRepository.findByIdAndOrganizationId(employeeId,organizationId)).thenReturn(Optional.of(employee));
        when(leaveRepository.existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                employeeId,List.of(LeaveStatus.APPROVED),workDate,workDate
        )).thenReturn(true);

        BusinessException exception=assertThrows(BusinessException.class,()->attendanceService.checkIn(new CheckInRequest(employeeId)));

        assertEquals("Employee has approved leave for today.",exception.getMessage());
        verify(attendanceRepository,never()).save(any());
        verifyNoInteractions(auditLogService);
    }

    @Test void checkIn_shouldThrowBusinessException_whenEmployeeAlreadyCheckedIn() {
        UUID organizationId=UUID.randomUUID(),employeeId=UUID.randomUUID(); Employee employee=employee(employeeId); when(tenantService.getOrganizationId()).thenReturn(organizationId); when(employeeRepository.findByIdAndOrganizationId(employeeId,organizationId)).thenReturn(Optional.of(employee)); when(attendanceRepository.existsByEmployeeAndWorkDate(employee, LocalDate.now())).thenReturn(true);
        BusinessException exception=assertThrows(BusinessException.class,()->attendanceService.checkIn(new CheckInRequest(employeeId)));
        assertEquals("Attendance has already been recorded for today.",exception.getMessage()); verify(attendanceRepository,never()).save(any()); verifyNoInteractions(auditLogService);
    }

    @Test void checkIn_shouldRejectAnotherCheckInAfterAttendanceWasAlreadyCompletedToday() {
        UUID organizationId=UUID.randomUUID(),employeeId=UUID.randomUUID();
        Employee employee=employee(employeeId);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(employeeRepository.findByIdAndOrganizationId(employeeId,organizationId)).thenReturn(Optional.of(employee));
        when(attendanceRepository.existsByEmployeeAndWorkDate(employee, LocalDate.now())).thenReturn(true);

        BusinessException exception=assertThrows(BusinessException.class,()->attendanceService.checkIn(new CheckInRequest(employeeId)));

        assertEquals("Attendance has already been recorded for today.",exception.getMessage());
        verify(attendanceRepository,never()).save(any());
        verifyNoInteractions(auditLogService);
    }

    @Test void checkIn_shouldThrowResourceNotFoundException_whenEmployeeMissing() {
        UUID organizationId=UUID.randomUUID(),employeeId=UUID.randomUUID(); when(tenantService.getOrganizationId()).thenReturn(organizationId); when(employeeRepository.findByIdAndOrganizationId(employeeId,organizationId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,()->attendanceService.checkIn(new CheckInRequest(employeeId))); verifyNoInteractions(attendanceRepository,auditLogService);
    }


    @Test void approveOvertime_shouldRecordDecisionForTenantAdmin() {
        UUID organizationId=UUID.randomUUID(),userId=UUID.randomUUID(),employeeId=UUID.randomUUID(),attendanceId=UUID.randomUUID();
        Employee employee=employee(employeeId);
        Attendance attendance=mock(Attendance.class);
        when(tenantService.getRole()).thenReturn(UserRole.ADMIN);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(tenantService.getUserId()).thenReturn(userId);
        when(attendanceRepository.findByIdAndEmployeeOrganizationId(attendanceId,organizationId)).thenReturn(Optional.of(attendance));
        when(attendance.getEmployee()).thenReturn(employee);
        when(attendance.getOvertimeApprovalStatus()).thenReturn(OvertimeApprovalStatus.PENDING);
        when(attendanceRepository.save(attendance)).thenReturn(attendance);

        attendanceService.approveOvertime(attendanceId);

        verify(attendance).setOvertimeApprovalStatus(OvertimeApprovalStatus.APPROVED);
        verify(attendance).setOvertimeDecidedByUserId(userId);
        verify(attendance).setOvertimeDecidedAt(any(LocalDateTime.class));
        verify(auditLogService).log(eq(AuditModule.ATTENDANCE),eq(AuditAction.APPROVE),any(),eq("Overtime approved for attendance."));
    }

    @Test void approveOvertime_shouldRejectManagerOutsideDirectReportScope() {
        UUID organizationId=UUID.randomUUID(),userId=UUID.randomUUID(),managerId=UUID.randomUUID(),otherManagerId=UUID.randomUUID(),employeeId=UUID.randomUUID(),attendanceId=UUID.randomUUID();
        Employee manager=employee(managerId),otherManager=employee(otherManagerId),employee=employee(employeeId);
        User user=mock(User.class);
        Attendance attendance=mock(Attendance.class);
        when(tenantService.getRole()).thenReturn(UserRole.MANAGER);
        when(tenantService.getUserId()).thenReturn(userId);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(userRepository.findByIdAndOrganization_Id(userId,organizationId)).thenReturn(Optional.of(user));
        when(user.getEmployee()).thenReturn(manager);
        when(manager.getIsManager()).thenReturn(true);
        when(attendanceRepository.findByIdAndEmployeeOrganizationId(attendanceId,organizationId)).thenReturn(Optional.of(attendance));
        when(attendance.getEmployee()).thenReturn(employee);
        when(employee.getManager()).thenReturn(otherManager);

        assertThrows(ResourceNotFoundException.class,()->attendanceService.approveOvertime(attendanceId));

        verify(attendanceRepository,never()).save(any());
    }

    @Test void rejectOvertime_shouldSetRejectedDecision() {
        UUID organizationId=UUID.randomUUID(),userId=UUID.randomUUID(),employeeId=UUID.randomUUID(),attendanceId=UUID.randomUUID();
        Employee employee=employee(employeeId);
        Attendance attendance=mock(Attendance.class);
        when(tenantService.getRole()).thenReturn(UserRole.ADMIN);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(tenantService.getUserId()).thenReturn(userId);
        when(attendanceRepository.findByIdAndEmployeeOrganizationId(attendanceId,organizationId)).thenReturn(Optional.of(attendance));
        when(attendance.getEmployee()).thenReturn(employee);
        when(attendance.getOvertimeApprovalStatus()).thenReturn(OvertimeApprovalStatus.PENDING);
        when(attendanceRepository.save(attendance)).thenReturn(attendance);

        attendanceService.rejectOvertime(attendanceId);

        verify(attendance).setOvertimeApprovalStatus(OvertimeApprovalStatus.REJECTED);
        verify(attendance).setOvertimeDecidedByUserId(userId);
        verify(auditLogService).log(eq(AuditModule.ATTENDANCE),eq(AuditAction.REJECT),any(),eq("Overtime rejected for attendance."));
    }

    @Test void checkOut_shouldSaveAuditAndReturnResponse_whenAttendanceIsOpen() {
        UUID organizationId=UUID.randomUUID(),employeeId=UUID.randomUUID(),attendanceId=UUID.randomUUID(); Employee employee=employee(employeeId); Attendance attendance=attendance(attendanceId,employee,LocalDateTime.now().minusHours(9)); when(tenantService.getOrganizationId()).thenReturn(organizationId); when(employeeRepository.findByIdAndOrganizationId(employeeId,organizationId)).thenReturn(Optional.of(employee)); when(attendanceRepository.findFirstByEmployeeAndCheckOutIsNullOrderByCheckInDesc(employee)).thenReturn(Optional.of(attendance)); when(attendanceRepository.save(attendance)).thenReturn(attendance);
        AttendanceResponse response=attendanceService.checkOut(new CheckOutRequest(employeeId));
        assertEquals(attendanceId,response.id()); verify(attendanceRepository).save(attendance); verify(auditLogService).log(AuditModule.ATTENDANCE,AuditAction.CHECK_OUT,attendanceId,"Employee checked out: ada@test.com");
    }


    @Test void startBreak_shouldMarkCurrentAttendanceAsOnBreak() {
        UUID organizationId=UUID.randomUUID(),userId=UUID.randomUUID(),employeeId=UUID.randomUUID();
        Employee employee=employee(employeeId);
        User user=mock(User.class);
        Attendance attendance=mock(Attendance.class);
        when(tenantService.getUserId()).thenReturn(userId);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(userRepository.findByIdAndOrganization_Id(userId,organizationId)).thenReturn(Optional.of(user));
        when(user.getEmployee()).thenReturn(employee);
        when(attendanceRepository.findFirstByEmployeeAndCheckOutIsNullOrderByCheckInDesc(employee)).thenReturn(Optional.of(attendance));
        when(attendance.getEmployee()).thenReturn(employee);
        when(attendanceRepository.save(attendance)).thenReturn(attendance);

        attendanceService.startBreakForCurrentEmployee();

        verify(attendance).setBreakStartedAt(any(LocalDateTime.class));
        verify(auditLogService).log(eq(AuditModule.ATTENDANCE),eq(AuditAction.UPDATE),any(),eq("Employee started a break."));
    }

    @Test void endBreak_shouldAddElapsedBreakMinutesAndClearActiveBreak() {
        UUID organizationId=UUID.randomUUID(),userId=UUID.randomUUID(),employeeId=UUID.randomUUID();
        Employee employee=employee(employeeId);
        User user=mock(User.class);
        Attendance attendance=mock(Attendance.class);
        when(tenantService.getUserId()).thenReturn(userId);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(userRepository.findByIdAndOrganization_Id(userId,organizationId)).thenReturn(Optional.of(user));
        when(user.getEmployee()).thenReturn(employee);
        when(attendanceRepository.findFirstByEmployeeAndCheckOutIsNullOrderByCheckInDesc(employee)).thenReturn(Optional.of(attendance));
        when(attendance.getEmployee()).thenReturn(employee);
        when(attendance.getBreakStartedAt()).thenReturn(LocalDateTime.now().minusMinutes(21));
        when(attendance.getActualBreakMinutes()).thenReturn(12);
        when(attendanceRepository.save(attendance)).thenReturn(attendance);

        attendanceService.endBreakForCurrentEmployee();

        org.mockito.ArgumentCaptor<Integer> breakCaptor=org.mockito.ArgumentCaptor.forClass(Integer.class);
        verify(attendance).setActualBreakMinutes(breakCaptor.capture());
        verify(attendance).setBreakStartedAt(null);
        org.junit.jupiter.api.Assertions.assertTrue(breakCaptor.getValue() >= 32);
        org.junit.jupiter.api.Assertions.assertTrue(breakCaptor.getValue() <= 34);
    }

    @Test void checkOut_shouldRejectWhenBreakIsStillActive() {
        UUID organizationId=UUID.randomUUID(),employeeId=UUID.randomUUID();
        Employee employee=employee(employeeId);
        Attendance attendance=mock(Attendance.class);
        when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(employeeRepository.findByIdAndOrganizationId(employeeId,organizationId)).thenReturn(Optional.of(employee));
        when(attendanceRepository.findFirstByEmployeeAndCheckOutIsNullOrderByCheckInDesc(employee)).thenReturn(Optional.of(attendance));
        when(attendance.getBreakStartedAt()).thenReturn(LocalDateTime.now().minusMinutes(5));

        assertThrows(BusinessException.class,()->attendanceService.checkOut(new CheckOutRequest(employeeId)));

        verify(attendanceRepository,never()).save(any());
    }

    @Test void checkOut_shouldThrowResourceNotFoundException_whenAttendanceMissing() {
        UUID organizationId=UUID.randomUUID(),employeeId=UUID.randomUUID(); Employee employee=employee(employeeId); when(tenantService.getOrganizationId()).thenReturn(organizationId); when(employeeRepository.findByIdAndOrganizationId(employeeId,organizationId)).thenReturn(Optional.of(employee)); when(attendanceRepository.findFirstByEmployeeAndCheckOutIsNullOrderByCheckInDesc(employee)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,()->attendanceService.checkOut(new CheckOutRequest(employeeId))); verify(attendanceRepository,never()).save(any()); verifyNoInteractions(auditLogService);
    }

    @Test void checkOut_shouldThrowBusinessException_whenAttendanceAlreadyCheckedOut() {
        UUID organizationId=UUID.randomUUID(),employeeId=UUID.randomUUID(); Employee employee=employee(employeeId); Attendance attendance=mock(Attendance.class); when(tenantService.getOrganizationId()).thenReturn(organizationId); when(employeeRepository.findByIdAndOrganizationId(employeeId,organizationId)).thenReturn(Optional.of(employee)); when(attendanceRepository.findFirstByEmployeeAndCheckOutIsNullOrderByCheckInDesc(employee)).thenReturn(Optional.of(attendance)); when(attendance.isCheckedOut()).thenReturn(true);
        BusinessException exception=assertThrows(BusinessException.class,()->attendanceService.checkOut(new CheckOutRequest(employeeId)));
        assertEquals("Employee has already checked out today.",exception.getMessage()); verify(attendanceRepository,never()).save(any()); verifyNoInteractions(auditLogService);
    }

    @Test void checkOut_shouldThrowResourceNotFoundException_whenEmployeeMissing() {
        UUID organizationId=UUID.randomUUID(),employeeId=UUID.randomUUID(); when(tenantService.getOrganizationId()).thenReturn(organizationId); when(employeeRepository.findByIdAndOrganizationId(employeeId,organizationId)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,()->attendanceService.checkOut(new CheckOutRequest(employeeId))); verifyNoInteractions(attendanceRepository,auditLogService);
    }

    @Test void findAll_shouldReturnMappedAttendanceForCurrentOrganization() {
        UUID organizationId=UUID.randomUUID(),employeeId=UUID.randomUUID(); Pageable pageable=PageRequest.of(0,10); Employee employee=employee(employeeId); Attendance attendance=attendance(UUID.randomUUID(),employee,LocalDateTime.now()); when(tenantService.getOrganizationId()).thenReturn(organizationId); when(attendanceRepository.findAllByEmployeeOrganizationId(organizationId,pageable)).thenReturn(new PageImpl<>(List.of(attendance),pageable,1));
        Page<AttendanceResponse> page=attendanceService.findAll(pageable);
        assertEquals(1,page.getTotalElements()); verify(attendanceRepository).findAllByEmployeeOrganizationId(organizationId,pageable); verifyNoInteractions(employeeRepository,auditLogService);
    }

    @Test void checkIn_shouldRejectEmployeeTryingToRecordAttendanceForAnotherEmployee() {
        UUID organizationId=UUID.randomUUID(),userId=UUID.randomUUID(),employeeId=UUID.randomUUID(),otherEmployeeId=UUID.randomUUID();
        Employee employee=employee(otherEmployeeId),currentEmployee=employee(employeeId); User user=mock(User.class);
        when(tenantService.getRole()).thenReturn(UserRole.EMPLOYEE); when(tenantService.getUserId()).thenReturn(userId); when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(employeeRepository.findByIdAndOrganizationId(otherEmployeeId,organizationId)).thenReturn(Optional.of(employee));
        when(userRepository.findByIdAndOrganization_Id(userId,organizationId)).thenReturn(Optional.of(user)); when(user.getEmployee()).thenReturn(currentEmployee);
        assertThrows(ResourceNotFoundException.class,()->attendanceService.checkIn(new CheckInRequest(otherEmployeeId)));
        verify(attendanceRepository,never()).save(any()); verifyNoInteractions(auditLogService);
    }

    @Test void findAll_shouldLimitManagerToDirectReports() {
        UUID organizationId=UUID.randomUUID(),userId=UUID.randomUUID(),managerId=UUID.randomUUID(),employeeId=UUID.randomUUID();
        Pageable pageable=PageRequest.of(0,10); Employee manager=employee(managerId),report=employee(employeeId); when(manager.getIsManager()).thenReturn(true);
        User user=mock(User.class); Attendance attendance=attendance(UUID.randomUUID(),report,LocalDateTime.now());
        when(tenantService.getRole()).thenReturn(UserRole.MANAGER); when(tenantService.getUserId()).thenReturn(userId); when(tenantService.getOrganizationId()).thenReturn(organizationId);
        when(userRepository.findByIdAndOrganization_Id(userId,organizationId)).thenReturn(Optional.of(user)); when(user.getEmployee()).thenReturn(manager);
        when(attendanceRepository.findAllByEmployee_Manager_IdAndEmployee_Organization_Id(managerId,organizationId,pageable)).thenReturn(new PageImpl<>(List.of(attendance),pageable,1));
        Page<AttendanceResponse> page=attendanceService.findAll(pageable);
        assertEquals(1,page.getTotalElements()); verify(attendanceRepository).findAllByEmployee_Manager_IdAndEmployee_Organization_Id(managerId,organizationId,pageable);
        verify(attendanceRepository,never()).findAllByEmployeeOrganizationId(any(),any());
    }

    private Employee employee(UUID id){Employee employee=mock(Employee.class); lenient().when(employee.getId()).thenReturn(id); lenient().when(employee.getFirstName()).thenReturn("Ada"); lenient().when(employee.getLastName()).thenReturn("Lovelace"); lenient().when(employee.getEmail()).thenReturn("ada@test.com"); return employee;}
    private Attendance attendance(UUID id,Employee employee,LocalDateTime checkIn){Attendance attendance=mock(Attendance.class); lenient().when(attendance.getId()).thenReturn(id); lenient().when(attendance.getEmployee()).thenReturn(employee); lenient().when(attendance.getWorkDate()).thenReturn(LocalDate.now()); lenient().when(attendance.getCheckIn()).thenReturn(checkIn); lenient().when(attendance.getCheckOut()).thenReturn(LocalDateTime.now()); lenient().when(attendance.getWorkingMinutes()).thenReturn(540); lenient().when(attendance.getOvertimeMinutes()).thenReturn(60); lenient().when(attendance.getActualBreakMinutes()).thenReturn(0); lenient().when(attendance.getScheduledBreakMinutes()).thenReturn(30); lenient().when(attendance.getBreakStartedAt()).thenReturn(null); lenient().when(attendance.getStatus()).thenReturn(AttendanceStatus.PRESENT); lenient().when(attendance.getNotes()).thenReturn(null); lenient().when(attendance.isCheckedOut()).thenReturn(false); return attendance;}
}
