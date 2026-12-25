package com.workpulse.employee.service.impl;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.branch.entity.Branch;
import com.workpulse.branch.enums.BranchStatus;
import com.workpulse.branch.repository.BranchRepository;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.auth.repository.UserRepository;
import com.workpulse.auth.service.RefreshTokenService;
import com.workpulse.auth.entity.User;
import com.workpulse.auth.enums.UserRole;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.department.entity.Department;
import com.workpulse.department.enums.DepartmentStatus;
import com.workpulse.department.repository.DepartmentRepository;
import com.workpulse.employee.dto.request.CreateEmployeeRequest;
import com.workpulse.employee.dto.request.OffboardEmployeeRequest;
import com.workpulse.employee.dto.request.RehireEmployeeRequest;
import com.workpulse.employee.dto.request.UpdateEmployeeRequest;
import com.workpulse.employee.dto.response.EmployeeResponse;
import com.workpulse.employee.dto.response.EmployeeEmploymentPeriodResponse;
import com.workpulse.employee.dto.response.EmployeeAssignmentHistoryResponse;
import com.workpulse.employee.dto.response.ManagerTeamMemberResponse;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.entity.EmployeeEmploymentPeriod;
import com.workpulse.employee.entity.EmployeeAssignmentHistory;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.mapper.EmployeeMapper;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.employee.repository.EmployeeEmploymentPeriodRepository;
import com.workpulse.employee.repository.EmployeeAssignmentHistoryRepository;
import com.workpulse.employee.service.EmployeeService;
import com.workpulse.invitation.service.InvitationService;
import com.workpulse.organization.entity.Organization;
import com.workpulse.payroll.entity.EmployeeSalaryHistory;
import com.workpulse.payroll.repository.EmployeeSalaryHistoryRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import jakarta.transaction.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmployeeServiceImpl implements EmployeeService {

    private final TenantService tenantService;
    private final EmployeeRepository employeeRepository;
    private final EmployeeEmploymentPeriodRepository employmentPeriodRepository;
    private final EmployeeAssignmentHistoryRepository assignmentHistoryRepository;
    private final DepartmentRepository departmentRepository;
    private final BranchRepository branchRepository;
    private final AuditLogService auditLogService;
    private final InvitationService invitationService;
    private final UserRepository userRepository;
    private final RefreshTokenService refreshTokenService;
    private final EmployeeSalaryHistoryRepository salaryHistoryRepository;

    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public EmployeeResponse create(CreateEmployeeRequest request) {

        log.info("Creating employee with email: {}", request.email());

        if (employeeRepository.existsByEmail(request.email())) {

            log.warn("Employee creation failed. Email already exists: {}", request.email());

            throw new BusinessException("Employee email already exists.");
        }

        Organization organization = tenantService.getCurrentOrganization();

        UUID organizationId = organization.getId();

        Department department = departmentRepository
                .findByIdAndOrganizationId(
                        request.departmentId(),
                        organizationId
                )
                .filter(value -> value.getStatus() == DepartmentStatus.ACTIVE)
                .orElseThrow(() -> {

                    log.warn("Department not found. Id: {}", request.departmentId());

                    return new ResourceNotFoundException("Department not found.");
                });

        Branch branch = branchRepository.findByIdAndOrganizationId(request.branchId(), organizationId)
                .filter(value -> value.getStatus() == BranchStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Active branch not found."));

        Employee employee = EmployeeMapper.toEntity(
                request,
                organization,
                department,
                branch
        );

        employee.setManager(resolveManager(request.managerId(), null));
        employee.setIsManager(Boolean.TRUE.equals(request.isManager()));
        Employee savedEmployee = employeeRepository.save(employee);
        EmployeeEmploymentPeriod initialEmploymentPeriod = new EmployeeEmploymentPeriod();
        initialEmploymentPeriod.setEmployee(savedEmployee);
        initialEmploymentPeriod.setOrganization(organization);
        initialEmploymentPeriod.setStartDate(request.hireDate());
        initialEmploymentPeriod.setCurrent(true);
        initialEmploymentPeriod.setEndDateEstimated(false);
        employmentPeriodRepository.save(initialEmploymentPeriod);
        createAssignmentHistory(savedEmployee, request.hireDate(), branch, department, savedEmployee.getManager(), false);
        EmployeeSalaryHistory initialSalary = new EmployeeSalaryHistory();
        initialSalary.setEmployee(savedEmployee);
        initialSalary.setOrganization(organization);
        initialSalary.setEffectiveFrom(request.hireDate());
        initialSalary.setSalary(request.salary());
        initialSalary.setReason("Initial salary from employee profile");
        initialSalary.setCreatedByUserId(tenantService.getUserId());
        salaryHistoryRepository.save(initialSalary);

        invitationService.createInvitation(savedEmployee, organization);

        auditLogService.log(
                AuditModule.EMPLOYEE,
                AuditAction.CREATE,
                savedEmployee.getId(),
                "Employee created: "
                        + savedEmployee.getFirstName()
                        + " "
                        + savedEmployee.getLastName()
        );

        log.info("Employee created successfully. Id: {}", savedEmployee.getId());

        return EmployeeMapper.toResponse(savedEmployee);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public Page<EmployeeResponse> findAll(Pageable pageable) {

        log.info(
                "Fetching employees. Page: {}, Size: {}",
                pageable.getPageNumber(),
                pageable.getPageSize()
        );

        return employeeRepository
                .findAllByOrganizationId(
                        tenantService.getOrganizationId(),
                        pageable
                )
                .map(EmployeeMapper::toResponse);
    }


    @Override
    @Transactional
    @PreAuthorize("hasRole('MANAGER')")
    public Page<ManagerTeamMemberResponse> findMyTeam(Pageable pageable) {
        User currentUser = userRepository.findByIdAndOrganization_Id(
                tenantService.getUserId(), tenantService.getOrganizationId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        Employee manager = currentUser.getEmployee();
        if (manager == null || !Boolean.TRUE.equals(manager.getIsManager())) {
            throw new BusinessException("The current user is not assigned as a manager.");
        }
        return employeeRepository.findAllByManager_IdAndOrganizationId(
                manager.getId(), tenantService.getOrganizationId(), pageable)
                .map(employee -> new ManagerTeamMemberResponse(
                        employee.getId(),
                        employee.getFirstName(),
                        employee.getLastName(),
                        employee.getEmail(),
                        employee.getJobTitle(),
                        employee.getHireDate(),
                        employee.getStatus(),
                        employee.getDepartment().getId(),
                        employee.getBranch().getId(),
                        employee.getManager() == null ? null : employee.getManager().getId()
                ));
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public EmployeeResponse findById(UUID id) {

        log.info("Fetching employee. Id: {}", id);

        Employee employee = getEmployeeById(id);

        return EmployeeMapper.toResponse(employee);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @Transactional
    public EmployeeResponse update(UUID id, UpdateEmployeeRequest request) {

        log.info("Updating employee. Id: {}", id);

        Employee employee = getEmployeeById(id);
        if (employee.getStatus() == EmployeeStatus.INACTIVE) {
            throw new BusinessException("Inactive employees can only be changed through the rehire workflow.");
        }

        if (!employee.getEmail().equalsIgnoreCase(request.email())) {
            throw new BusinessException("Employee email cannot be changed after creation.");
        }

        if (employeeRepository.existsByEmailAndIdNot(request.email(), id)) {

            log.warn(
                    "Employee update failed. Email already exists: {}",
                    request.email()
            );

            throw new BusinessException("Employee email already exists.");
        }

        employee.setFirstName(request.firstName());
        employee.setLastName(request.lastName());
        employee.setEmail(request.email());
        employee.setPhone(request.phone());
        employee.setJobTitle(request.jobTitle());
        if (!Objects.equals(employee.getHireDate(), request.hireDate())) {
            throw new BusinessException("Hire date can only be changed through the rehire workflow.");
        }
        if (!Objects.equals(employee.getSalary(), request.salary())) {
            LocalDate effectiveFrom = LocalDate.now();
            EmployeeSalaryHistory salaryHistory = salaryHistoryRepository
                    .findByEmployee_IdAndOrganization_IdAndEffectiveFrom(
                            employee.getId(), tenantService.getOrganizationId(), effectiveFrom
                    )
                    .orElseGet(() -> {
                        EmployeeSalaryHistory history = new EmployeeSalaryHistory();
                        history.setEmployee(employee);
                        history.setOrganization(tenantService.getCurrentOrganization());
                        history.setEffectiveFrom(effectiveFrom);
                        history.setCreatedByUserId(tenantService.getUserId());
                        return history;
                    });
            salaryHistory.setSalary(request.salary());
            salaryHistory.setReason("Salary updated from employee profile");
            salaryHistoryRepository.save(salaryHistory);
        }
        employee.setSalary(request.salary());

        Department department = departmentRepository.findByIdAndOrganizationId(
                        request.departmentId(), tenantService.getOrganizationId())
                .filter(value -> value.getStatus() == DepartmentStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Active department not found."));
        Branch branch = branchRepository.findByIdAndOrganizationId(
                        request.branchId(), tenantService.getOrganizationId())
                .filter(value -> value.getStatus() == BranchStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Active branch not found."));
        Employee manager = resolveManager(request.managerId(), employee.getId());
        if (Boolean.TRUE.equals(employee.getIsManager()) && !Boolean.TRUE.equals(request.isManager())
                && employeeRepository.existsByManager_Id(employee.getId())) {
            throw new BusinessException("Reassign direct reports before removing this manager designation.");
        }
        recordAssignmentChange(employee, branch, department, manager);
        employee.setDepartment(department);
        employee.setBranch(branch);
        employee.setManager(manager);
        employee.setIsManager(Boolean.TRUE.equals(request.isManager()));
        userRepository.findByEmployee_Id(employee.getId()).ifPresent(user -> { user.setRole(employee.getIsManager() ? UserRole.MANAGER : UserRole.EMPLOYEE); userRepository.save(user); });

        Employee updatedEmployee = employeeRepository.save(employee);

        auditLogService.log(
                AuditModule.EMPLOYEE,
                AuditAction.UPDATE,
                updatedEmployee.getId(),
                "Employee updated: "
                        + updatedEmployee.getFirstName()
                        + " "
                        + updatedEmployee.getLastName()
        );

        log.info("Employee updated successfully. Id: {}", id);

        return EmployeeMapper.toResponse(updatedEmployee);
    }

    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public void offboard(UUID id) {
        offboard(id, null);
    }

    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public void offboard(UUID id, OffboardEmployeeRequest request) {
        Employee employee = getEmployeeById(id);

        if (employeeRepository.existsByManager_Id(employee.getId())) {
            throw new BusinessException("Reassign direct reports before offboarding this manager.");
        }
        if (employee.getStatus() != EmployeeStatus.INACTIVE) {
            LocalDate today = LocalDate.now(ZoneId.of(employee.getOrganization().getTimezone()));
            LocalDate endDate = request == null || request.endDate() == null ? today : request.endDate();
            if (endDate.isAfter(today)) {
                throw new BusinessException("Termination date cannot be in the future.");
            }
            EmployeeEmploymentPeriod period = employmentPeriodRepository
                    .findFirstByEmployee_IdAndOrganization_IdAndCurrentTrue(
                            employee.getId(), tenantService.getOrganizationId()
                    )
                    .orElseThrow(() -> new BusinessException("The active employment period could not be found."));
            if (endDate.isBefore(period.getStartDate())) {
                throw new BusinessException("Termination date cannot be before the employment start date.");
            }
            period.setEndDate(endDate);
            String reason = request == null ? null : request.reason();
            period.setTerminationReason(reason == null || reason.isBlank() ? null : reason.trim());
            period.setEndDateEstimated(false);
            period.setCurrent(false);
            employmentPeriodRepository.save(period);

            EmployeeAssignmentHistory assignment = assignmentHistoryRepository
                    .findFirstByEmployee_IdAndOrganization_IdAndCurrentTrue(
                            employee.getId(), tenantService.getOrganizationId()
                    )
                    .orElseThrow(() -> new BusinessException("The current organization assignment could not be found."));
            if (endDate.isBefore(assignment.getEffectiveFrom())) {
                if (!Boolean.TRUE.equals(assignment.getLegacySnapshot())) {
                    throw new BusinessException("Termination date cannot be before the current assignment start date.");
                }
                assignment.setEffectiveTo(assignment.getEffectiveFrom());
            } else {
                assignment.setEffectiveTo(endDate);
            }
            assignment.setCurrent(false);
            assignmentHistoryRepository.save(assignment);

            employee.setStatus(EmployeeStatus.INACTIVE);
            employeeRepository.save(employee);

            auditLogService.log(
                    AuditModule.EMPLOYEE,
                    AuditAction.UPDATE,
                    employee.getId(),
                    "Employee offboarded: "
                            + employee.getFirstName()
                            + " "
                            + employee.getLastName()
            );
        }

        userRepository.findByEmployee_Id(employee.getId()).ifPresent(user -> {
            if (Boolean.TRUE.equals(user.getEnabled())) {
                user.setTokenVersion(Math.addExact(user.getTokenVersion(), 1));
            }
            user.setEnabled(false);
            refreshTokenService.revokeAll(user);
            userRepository.save(user);
        });
    }

    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public EmployeeResponse rehire(UUID id, RehireEmployeeRequest request) {
        Employee employee = getEmployeeById(id);
        if (employee.getStatus() != EmployeeStatus.INACTIVE) {
            throw new BusinessException("Only inactive employees can be rehired.");
        }
        if (request.hireDate().isAfter(LocalDate.now(ZoneId.of(employee.getOrganization().getTimezone())))) {
            throw new BusinessException("Rehire date cannot be in the future.");
        }

        UUID organizationId = tenantService.getOrganizationId();
        EmployeeEmploymentPeriod previousPeriod = employmentPeriodRepository
                .findFirstByEmployee_IdAndOrganization_IdOrderByStartDateDesc(employee.getId(), organizationId)
                .orElseThrow(() -> new BusinessException("Previous employment history could not be found."));

        if (Boolean.TRUE.equals(previousPeriod.getCurrent())) {
            throw new BusinessException("The employee already has an active employment period.");
        }
        if (previousPeriod.getEndDate() != null && !request.hireDate().isAfter(previousPeriod.getEndDate())) {
            throw new BusinessException("Rehire date must be after the previous employment period.");
        }
        if (previousPeriod.getEndDate() == null) {
            if (!Boolean.TRUE.equals(previousPeriod.getEndDateEstimated())
                    || !request.hireDate().isAfter(previousPeriod.getStartDate())) {
                throw new BusinessException("The previous employment period has no verified termination date.");
            }
            previousPeriod.setEndDate(request.hireDate().minusDays(1));
            employmentPeriodRepository.save(previousPeriod);
        }
        if (salaryHistoryRepository.existsByEmployee_IdAndOrganization_IdAndEffectiveFrom(
                employee.getId(), organizationId, request.hireDate()
        )) {
            throw new BusinessException("A salary history entry already exists for the rehire date.");
        }

        Department department = departmentRepository.findByIdAndOrganizationId(
                        request.departmentId(), organizationId)
                .filter(value -> value.getStatus() == DepartmentStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Active department not found."));
        Branch branch = branchRepository.findByIdAndOrganizationId(request.branchId(), organizationId)
                .filter(value -> value.getStatus() == BranchStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Active branch not found."));

        employee.setHireDate(request.hireDate());
        employee.setSalary(request.salary());
        employee.setDepartment(department);
        employee.setBranch(branch);
        employee.setManager(resolveManager(request.managerId(), employee.getId()));
        employee.setIsManager(Boolean.TRUE.equals(request.isManager()));
        employee.setStatus(EmployeeStatus.ACTIVE);
        Employee reactivatedEmployee = employeeRepository.save(employee);

        EmployeeEmploymentPeriod newPeriod = new EmployeeEmploymentPeriod();
        newPeriod.setEmployee(reactivatedEmployee);
        newPeriod.setOrganization(reactivatedEmployee.getOrganization());
        newPeriod.setStartDate(request.hireDate());
        newPeriod.setCurrent(true);
        newPeriod.setEndDateEstimated(false);
        employmentPeriodRepository.save(newPeriod);
        createAssignmentHistory(
                reactivatedEmployee,
                request.hireDate(),
                branch,
                department,
                reactivatedEmployee.getManager(),
                false
        );

        EmployeeSalaryHistory salaryHistory = new EmployeeSalaryHistory();
        salaryHistory.setEmployee(reactivatedEmployee);
        salaryHistory.setOrganization(reactivatedEmployee.getOrganization());
        salaryHistory.setEffectiveFrom(request.hireDate());
        salaryHistory.setSalary(request.salary());
        salaryHistory.setReason("Salary from rehire");
        salaryHistory.setCreatedByUserId(tenantService.getUserId());
        salaryHistoryRepository.save(salaryHistory);

        invitationService.resendInvitation(reactivatedEmployee.getId());

        auditLogService.log(
                AuditModule.EMPLOYEE,
                AuditAction.UPDATE,
                reactivatedEmployee.getId(),
                "Employee rehired: " + reactivatedEmployee.getFirstName() + " " + reactivatedEmployee.getLastName()
        );

        return EmployeeMapper.toResponse(reactivatedEmployee);
    }

    @Override
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public void delete(UUID id) {

        log.info("Deleting employee. Id: {}", id);

        Employee employee = getEmployeeById(id);

        auditLogService.log(
                AuditModule.EMPLOYEE,
                AuditAction.DELETE,
                employee.getId(),
                "Employee deleted: "
                        + employee.getFirstName()
                        + " "
                        + employee.getLastName()
        );

        employeeRepository.delete(employee);

        log.info("Employee deleted successfully. Id: {}", id);
    }


    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public List<EmployeeEmploymentPeriodResponse> findEmploymentPeriods(UUID id) {
        Employee employee = getEmployeeById(id);
        return employmentPeriodRepository
                .findAllByEmployee_IdAndOrganization_IdOrderByStartDateDesc(
                        employee.getId(), tenantService.getOrganizationId()
                )
                .stream()
                .map(period -> new EmployeeEmploymentPeriodResponse(
                        period.getId(),
                        period.getStartDate(),
                        period.getEndDate(),
                        period.getTerminationReason(),
                        period.getEndDateEstimated(),
                        period.getCurrent()
                ))
                .toList();
    }

    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public List<EmployeeAssignmentHistoryResponse> findAssignmentHistory(UUID id) {
        Employee employee = getEmployeeById(id);
        return assignmentHistoryRepository
                .findAllByEmployee_IdAndOrganization_IdOrderByEffectiveFromDesc(
                        employee.getId(), tenantService.getOrganizationId()
                )
                .stream()
                .map(assignment -> new EmployeeAssignmentHistoryResponse(
                        assignment.getId(),
                        assignment.getBranch().getId(),
                        assignment.getBranch().getName(),
                        assignment.getDepartment().getId(),
                        assignment.getDepartment().getName(),
                        assignment.getManager() == null ? null : assignment.getManager().getId(),
                        assignment.getManager() == null ? null : assignment.getManager().getFullName(),
                        assignment.getEffectiveFrom(),
                        assignment.getEffectiveTo(),
                        assignment.getCurrent(),
                        assignment.getLegacySnapshot()
                ))
                .toList();
    }

    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public List<EmployeeAssignmentHistoryResponse> findAssignmentHistory(UUID id) {
        Employee employee = getEmployeeById(id);
        return assignmentHistoryRepository
                .findAllByEmployee_IdAndOrganization_IdOrderByEffectiveFromDesc(
                        employee.getId(), tenantService.getOrganizationId()
                )
                .stream()
                .map(assignment -> new EmployeeAssignmentHistoryResponse(
                        assignment.getId(),
                        assignment.getBranch().getId(),
                        assignment.getBranch().getName(),
                        assignment.getDepartment().getId(),
                        assignment.getDepartment().getName(),
                        assignment.getManager() == null ? null : assignment.getManager().getId(),
                        assignment.getManager() == null ? null : assignment.getManager().getFullName(),
                        assignment.getEffectiveFrom(),
                        assignment.getEffectiveTo(),
                        assignment.getCurrent(),
                        assignment.getLegacySnapshot()
                ))
                .toList();
    }

    private void createAssignmentHistory(
            Employee employee,
            LocalDate effectiveFrom,
            Branch branch,
            Department department,
            Employee manager,
            boolean legacySnapshot
    ) {
        EmployeeAssignmentHistory assignment = new EmployeeAssignmentHistory();
        assignment.setEmployee(employee);
        assignment.setOrganization(employee.getOrganization());
        assignment.setBranch(branch);
        assignment.setDepartment(department);
        assignment.setManager(manager);
        assignment.setEffectiveFrom(effectiveFrom);
        assignment.setCurrent(true);
        assignment.setLegacySnapshot(legacySnapshot);
        assignmentHistoryRepository.save(assignment);
    }

    private void recordAssignmentChange(
            Employee employee,
            Branch newBranch,
            Department newDepartment,
            Employee newManager
    ) {
        UUID organizationId = tenantService.getOrganizationId();
        EmployeeAssignmentHistory current = assignmentHistoryRepository
                .findFirstByEmployee_IdAndOrganization_IdAndCurrentTrue(employee.getId(), organizationId)
                .orElse(null);

        if (current != null) {
            boolean currentMatchesEmployee = Objects.equals(current.getBranch().getId(), employee.getBranch().getId())
                    && Objects.equals(current.getDepartment().getId(), employee.getDepartment().getId())
                    && Objects.equals(
                            current.getManager() == null ? null : current.getManager().getId(),
                            employee.getManager() == null ? null : employee.getManager().getId()
                    );
            if (!currentMatchesEmployee) {
                throw new BusinessException("Employee assignment history is inconsistent with the current employee profile.");
            }
            boolean sameAssignment = Objects.equals(current.getBranch().getId(), newBranch.getId())
                    && Objects.equals(current.getDepartment().getId(), newDepartment.getId())
                    && Objects.equals(
                            current.getManager() == null ? null : current.getManager().getId(),
                            newManager == null ? null : newManager.getId()
                    );
            if (sameAssignment) {
                return;
            }
        }

        LocalDate effectiveDate = LocalDate.now(ZoneId.of(employee.getOrganization().getTimezone()));
        if (current == null && effectiveDate.isBefore(employee.getHireDate())) {
            effectiveDate = employee.getHireDate();
        }
        if (current != null) {
            if (effectiveDate.isBefore(current.getEffectiveFrom())) {
                throw new BusinessException("Assignment changes cannot be effective before the current assignment starts.");
            }
            if (effectiveDate.equals(current.getEffectiveFrom())) {
                current.setBranch(newBranch);
                current.setDepartment(newDepartment);
                current.setManager(newManager);
                assignmentHistoryRepository.save(current);
                return;
            }
            current.setEffectiveTo(effectiveDate.minusDays(1));
            current.setCurrent(false);
            assignmentHistoryRepository.save(current);
        }
        createAssignmentHistory(employee, effectiveDate, newBranch, newDepartment, newManager, false);
    }

    private Employee resolveManager(UUID managerId, UUID employeeId) {
        if (managerId == null) {
            return null;
        }
        Employee manager = employeeRepository.findByIdAndOrganizationId(
                managerId, tenantService.getOrganizationId())
                .filter(value -> value.getStatus() == EmployeeStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Active manager not found."));

        if (employeeId != null && employeeId.equals(managerId)) {
            throw new BusinessException("An employee cannot be their own manager.");
        }

        if (!Boolean.TRUE.equals(manager.getIsManager())) {
            throw new BusinessException("The selected employee is not designated as a manager.");
        }
        userRepository.findByEmployee_Id(managerId)
                .filter(user -> Boolean.TRUE.equals(user.getEnabled()))
                .orElseThrow(() -> new BusinessException("The selected manager must have an active user account."));

        Employee current = manager;
        while (current != null) {
            if (employeeId != null && employeeId.equals(current.getId())) {
                throw new BusinessException("The manager assignment would create a reporting cycle.");
            }
            current = current.getManager();
        }
        return manager;
    }

    private Employee getEmployeeById(UUID id) {

        UUID organizationId = tenantService.getOrganizationId();

        return employeeRepository
                .findByIdAndOrganizationId(id, organizationId)
                .orElseThrow(() -> {

                    log.warn(
                            "Employee not found. Id: {}, Organization: {}",
                            id,
                            organizationId
                    );

                    return new ResourceNotFoundException("Employee not found.");
                });
    }

}