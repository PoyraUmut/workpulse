package com.workpulse.leave.service.impl;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.auth.entity.User;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.leave.dto.request.CreateLeaveRequest;
import com.workpulse.leave.dto.request.CreateOwnLeaveRequest;
import com.workpulse.leave.dto.request.AdjustLeaveBalanceRequest;
import com.workpulse.leave.dto.response.LeaveResponse;
import com.workpulse.leave.dto.response.LeaveBalanceResponse;
import com.workpulse.leave.service.LeaveBalanceService;
import com.workpulse.leave.entity.LeaveRequest;
import com.workpulse.leave.enums.LeaveStatus;
import com.workpulse.leave.mapper.LeaveMapper;
import com.workpulse.leave.repository.LeaveRepository;
import com.workpulse.leave.service.LeaveService;
import com.workpulse.notification.dto.request.CreateNotificationRequest;
import com.workpulse.notification.enums.NotificationType;
import com.workpulse.notification.service.NotificationService;
import com.workpulse.holiday.entity.Holiday;
import com.workpulse.holiday.repository.HolidayRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.List;
import java.time.LocalDateTime;
import java.util.UUID;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.MonthDay;
import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class LeaveServiceImpl implements LeaveService {

    private final TenantService tenantService;
    private final LeaveRepository leaveRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final HolidayRepository holidayRepository;
    private final LeaveBalanceService leaveBalanceService;
    private final NotificationService notificationService;

    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public LeaveResponse create(CreateLeaveRequest request) {

        log.info("Creating leave request for employee: {}", request.employeeId());

        if (request.endDate().isBefore(request.startDate())) {
            throw new BusinessException("End date cannot be before start date.");
        }

        if (request.leaveType() == com.workpulse.leave.enums.LeaveType.ANNUAL
                && request.startDate().getYear() != request.endDate().getYear()) {
            throw new BusinessException("Annual leave requests must be within one calendar year.");
        }

        Employee employee = getEmployeeById(request.employeeId());

        boolean hasOverlappingLeave =
                leaveRepository.existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        employee.getId(),
                        List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED),
                        request.endDate(),
                        request.startDate()
                );

        if (hasOverlappingLeave) {
            throw new BusinessException(
                    "Employee already has a leave request for the selected dates."
            );
        }

        int chargeableDays = calculateChargeableDays(request.startDate(), request.endDate());
        if (chargeableDays == 0) {
            throw new BusinessException("The selected leave period contains no working days.");
        }

        LeaveRequest leave = LeaveMapper.toEntity(request, employee, chargeableDays);

        LeaveRequest savedLeave = leaveRepository.save(leave);

        auditLogService.log(
                AuditModule.LEAVE,
                AuditAction.CREATE,
                savedLeave.getId(),
                "Leave request created for employee: "
                        + employee.getFirstName()
                        + " "
                        + employee.getLastName()
        );

        log.info("Leave request created successfully. Id: {}", savedLeave.getId());

        return LeaveMapper.toResponse(savedLeave);
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('EMPLOYEE')")
    public LeaveResponse createForCurrentEmployee(CreateOwnLeaveRequest request) {
        User currentUser = userRepository
                .findByIdAndOrganization_Id(
                        tenantService.getUserId(),
                        tenantService.getOrganizationId()
                )
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        Employee employee = currentUser.getEmployee();

        if (employee == null) {
            throw new BusinessException("The current user is not linked to an employee record.");
        }

        return create(new CreateLeaveRequest(
                employee.getId(),
                request.leaveType(),
                request.startDate(),
                request.endDate(),
                request.reason()
        ));
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('EMPLOYEE')")
    public Page<LeaveResponse> findForCurrentEmployee(Pageable pageable) {
        User currentUser = userRepository
                .findByIdAndOrganization_Id(
                        tenantService.getUserId(),
                        tenantService.getOrganizationId()
                )
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        Employee employee = currentUser.getEmployee();

        if (employee == null) {
            throw new BusinessException("The current user is not linked to an employee record.");
        }

        return leaveRepository
                .findAllByEmployee_IdAndEmployee_Organization_Id(
                        employee.getId(),
                        tenantService.getOrganizationId(),
                        pageable
                )
                .map(LeaveMapper::toResponse);
    }

    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER')")
    public Page<LeaveResponse> findAll(Pageable pageable) {

        if (tenantService.getRole() == UserRole.MANAGER) {
            Employee manager = getCurrentManager();
            return leaveRepository.findAllByEmployee_Manager_IdAndEmployee_Organization_Id(
                    manager.getId(), tenantService.getOrganizationId(), pageable)
                    .map(LeaveMapper::toResponse);
        }
        return leaveRepository.findAllByEmployeeOrganizationId(
                tenantService.getOrganizationId(), pageable).map(LeaveMapper::toResponse);
    }

    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER')")
    public LeaveResponse findById(UUID id) {

        LeaveRequest leave = getLeaveById(id);
        assertManagerOwnsLeave(leave);
        return LeaveMapper.toResponse(leave);
    }

    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER')")
    public LeaveResponse approve(UUID id) {

        LeaveRequest leave = getLeaveById(id);
        assertManagerOwnsLeave(leave);

        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw new BusinessException(
                    "Only pending leave requests can be approved."
            );
        }

        User approver = userRepository
                .findByIdAndOrganization_Id(
                        tenantService.getUserId(),
                        tenantService.getOrganizationId()
                )
                .orElseThrow(() -> new ResourceNotFoundException("Approving user not found."));

        if (approver.getEmployee() != null) {
            leave.setApprovedBy(approver.getEmployee());
        }

        leaveBalanceService.recordUsage(leave);
        leave.setApprovedAt(LocalDateTime.now());
        leave.setStatus(LeaveStatus.APPROVED);

        LeaveRequest updatedLeave = leaveRepository.save(leave);

        auditLogService.log(
                AuditModule.LEAVE,
                AuditAction.APPROVE,
                updatedLeave.getId(),
                "Leave request approved."
        );

        notifyEmployee(updatedLeave, "İzin talebiniz onaylandı", "İzin talebiniz " + updatedLeave.getStartDate() + " - " + updatedLeave.getEndDate() + " tarihleri için onaylandı.");

        log.info("Leave request approved: {}", updatedLeave.getId());

        return LeaveMapper.toResponse(updatedLeave);
    }

    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER')")
    public LeaveResponse reject(UUID id) {

        LeaveRequest leave = getLeaveById(id);
        assertManagerOwnsLeave(leave);

        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw new BusinessException(
                    "Only pending leave requests can be rejected."
            );
        }

        leave.setStatus(LeaveStatus.REJECTED);

        LeaveRequest updatedLeave = leaveRepository.save(leave);

        auditLogService.log(
                AuditModule.LEAVE,
                AuditAction.REJECT,
                updatedLeave.getId(),
                "Leave request rejected."
        );

        notifyEmployee(updatedLeave, "İzin talebiniz reddedildi", "İzin talebiniz " + updatedLeave.getStartDate() + " - " + updatedLeave.getEndDate() + " tarihleri için reddedildi.");

        log.info("Leave request rejected: {}", updatedLeave.getId());

        return LeaveMapper.toResponse(updatedLeave);
    }


    @Override
    @Transactional
    @PreAuthorize("hasRole('EMPLOYEE')")
    public LeaveResponse cancelOwn(UUID id) {
        User currentUser = userRepository
                .findByIdAndOrganization_Id(tenantService.getUserId(), tenantService.getOrganizationId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        Employee employee = currentUser.getEmployee();
        if (employee == null) {
            throw new BusinessException("The current user is not linked to an employee record.");
        }

        LeaveRequest leave = getLeaveById(id);
        if (!employee.getId().equals(leave.getEmployee().getId())) {
            throw new ResourceNotFoundException("Leave request not found.");
        }
        if (leave.getStatus() != LeaveStatus.PENDING && leave.getStatus() != LeaveStatus.APPROVED) {
            throw new BusinessException("Only pending or approved leave requests can be cancelled.");
        }
        if (!leave.getStartDate().isAfter(LocalDate.now())) {
            throw new BusinessException("Leave requests can only be cancelled before the start date.");
        }

        if (leave.getStatus() == LeaveStatus.APPROVED) {
            leaveBalanceService.reverseUsage(leave);
        }
        leave.setStatus(LeaveStatus.CANCELLED);
        LeaveRequest cancelledLeave = leaveRepository.save(leave);
        auditLogService.log(
                AuditModule.LEAVE,
                AuditAction.CANCEL,
                cancelledLeave.getId(),
                "Leave request cancelled by employee."
        );
        return LeaveMapper.toResponse(cancelledLeave);
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('EMPLOYEE')")
    public LeaveBalanceResponse getCurrentBalance() {
        User currentUser = userRepository
                .findByIdAndOrganization_Id(tenantService.getUserId(), tenantService.getOrganizationId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        Employee employee = currentUser.getEmployee();
        if (employee == null) {
            throw new BusinessException("The current user is not linked to an employee record.");
        }
        return leaveBalanceService.getCurrentBalance(employee);
    }

    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public LeaveBalanceResponse adjustBalance(UUID employeeId, AdjustLeaveBalanceRequest request) {
        if (tenantService.getRole() != UserRole.ADMIN) {
            throw new BusinessException("Only organization administrators can adjust leave balances.");
        }
        Employee employee = getEmployeeById(employeeId);
        LeaveBalanceResponse balance = leaveBalanceService.adjustBalance(
                employee, request.daysDelta(), request.reason());
        auditLogService.log(
                AuditModule.LEAVE,
                AuditAction.UPDATE,
                employee.getId(),
                "Annual leave balance adjusted by " + request.daysDelta() + " day(s)."
        );
        return balance;
    }

    private void notifyEmployee(LeaveRequest leave, String title, String message) {
        userRepository.findByEmployee_IdAndOrganization_Id(
                leave.getEmployee().getId(),
                tenantService.getOrganizationId()
        ).ifPresent(user -> notificationService.create(
                new CreateNotificationRequest(title, message, NotificationType.LEAVE, user.getId())
        ));
    }

    private int calculateChargeableDays(LocalDate startDate, LocalDate endDate) {
        UUID organizationId = tenantService.getOrganizationId();
        Set<LocalDate> holidays = new HashSet<>();

        holidayRepository.findAllByOrganizationIdAndDateBetween(organizationId, startDate, endDate)
                .forEach(holiday -> holidays.add(holiday.getDate()));

        holidayRepository.findAllByOrganizationIdAndRecurringTrue(organizationId)
                .stream()
                .map(Holiday::getDate)
                .map(MonthDay::from)
                .forEach(monthDay -> {
                    for (int year = startDate.getYear(); year <= endDate.getYear(); year++) {
                        try {
                            LocalDate recurringDate = monthDay.atYear(year);
                            if (!recurringDate.isBefore(startDate) && !recurringDate.isAfter(endDate)) {
                                holidays.add(recurringDate);
                            }
                        } catch (java.time.DateTimeException ignored) {
                        }
                    }
                });

        int total = 0;
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            DayOfWeek day = date.getDayOfWeek();
            if (day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY && !holidays.contains(date)) {
                total++;
            }
        }
        return total;
    }

    private Employee getCurrentManager() {
        User user = userRepository.findByIdAndOrganization_Id(tenantService.getUserId(), tenantService.getOrganizationId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        Employee manager = user.getEmployee();
        if (manager == null || !Boolean.TRUE.equals(manager.getIsManager())) {
            throw new BusinessException("The current user is not assigned as a manager.");
        }
        return manager;
    }

    private void assertManagerOwnsLeave(LeaveRequest leave) {
        if (tenantService.getRole() == UserRole.MANAGER) {
            Employee manager = getCurrentManager();
            if (leave.getEmployee().getManager() == null || !manager.getId().equals(leave.getEmployee().getManager().getId())) {
                throw new ResourceNotFoundException("Leave request not found.");
            }
        }
    }

    private Employee getEmployeeById(UUID employeeId) {

        return employeeRepository
                .findByIdAndOrganizationId(
                        employeeId,
                        tenantService.getOrganizationId()
                )
                .orElseThrow(() -> {

                    log.warn(
                            "Employee not found. Id: {}, Organization: {}",
                            employeeId,
                            tenantService.getOrganizationId()
                    );

                    return new ResourceNotFoundException("Employee not found.");
                });
    }

    private LeaveRequest getLeaveById(UUID id) {

        return leaveRepository
                .findByIdAndEmployeeOrganizationId(
                        id,
                        tenantService.getOrganizationId()
                )
                .orElseThrow(() -> {

                    log.warn(
                            "Leave request not found. Id: {}, Organization: {}",
                            id,
                            tenantService.getOrganizationId()
                    );

                    return new ResourceNotFoundException("Leave request not found.");
                });
    }

}