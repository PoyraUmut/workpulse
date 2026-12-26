package com.workpulse.employee.repository;

import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.enums.EmployeeStatus;
import com.workpulse.employee.enums.EmployeeWorkMode;
import com.workpulse.leave.enums.LeaveStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface EmployeeRepository extends JpaRepository<Employee, UUID> {

    boolean existsByEmail(String email);

    long countByBranch_IdAndStatusIn(UUID branchId, java.util.Collection<EmployeeStatus> statuses);

    boolean existsByEmailAndIdNot(String email, UUID id);

    @EntityGraph(attributePaths = "manager")
    Optional<Employee> findByIdAndOrganizationId(
            UUID id,
            UUID organizationId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Employee e where e.id = :employeeId and e.organization.id = :organizationId")
    Optional<Employee> findByIdAndOrganizationIdForUpdate(
            @Param("employeeId") UUID employeeId,
            @Param("organizationId") UUID organizationId
    );

    Page<Employee> findAllByManager_IdAndOrganizationId(UUID managerId, UUID organizationId, Pageable pageable);

    boolean existsByManager_Id(UUID managerId);

    Page<Employee> findAllByOrganizationId(
            UUID organizationId,
            Pageable pageable
    );

    long countByOrganizationId(UUID organizationId);

    long countByOrganizationIdAndStatus(
            UUID organizationId,
            EmployeeStatus status
    );

    @Query("""
            select count(distinct e.id)
            from Employee e
            where e.organization.id = :organizationId
              and e.status = :employeeStatus
              and e.workMode in :workModes
              and exists (
                  select period.id
                  from EmployeeEmploymentPeriod period
                  where period.employee.id = e.id
                    and period.organization.id = :organizationId
                    and period.startDate <= :workDate
                    and (
                        period.current = true
                        or (
                            period.endDate is not null
                            and period.endDateEstimated = false
                            and period.endDate >= :workDate
                        )
                    )
              )
              and not exists (
                  select assignment.id
                  from ShiftAssignment assignment
                  where assignment.employee.id = e.id
                    and assignment.organization.id = :organizationId
                    and assignment.active = true
                    and assignment.startAt < :dayEnd
                    and assignment.endAt >= :dayStart
              )
              and not exists (
                  select leaveRequest.id
                  from LeaveRequest leaveRequest
                  where leaveRequest.employee.id = e.id
                    and leaveRequest.status = :leaveStatus
                    and leaveRequest.startDate <= :workDate
                    and leaveRequest.endDate >= :workDate
              )
            """)
    long countExpectedStandardEmployees(
            @Param("organizationId") UUID organizationId,
            @Param("employeeStatus") EmployeeStatus employeeStatus,
            @Param("workModes") Collection<EmployeeWorkMode> workModes,
            @Param("leaveStatus") LeaveStatus leaveStatus,
            @Param("workDate") LocalDate workDate,
            @Param("dayStart") java.time.LocalDateTime dayStart,
            @Param("dayEnd") java.time.LocalDateTime dayEnd
    );


    @Query("""
            select count(distinct e.id)
            from Employee e
            where e.organization.id = :organizationId
              and e.status = :employeeStatus
              and e.workMode in :workModes
              and (:branchId is null or e.branch.id = :branchId)
              and (:departmentId is null or e.department.id = :departmentId)
              and (:employeeId is null or e.id = :employeeId)
              and exists (
                  select period.id
                  from EmployeeEmploymentPeriod period
                  where period.employee.id = e.id
                    and period.organization.id = :organizationId
                    and period.startDate <= :workDate
                    and (
                        period.current = true
                        or (
                            period.endDate is not null
                            and period.endDateEstimated = false
                            and period.endDate >= :workDate
                        )
                    )
              )
              and not exists (
                  select assignment.id
                  from ShiftAssignment assignment
                  where assignment.employee.id = e.id
                    and assignment.organization.id = :organizationId
                    and assignment.active = true
                    and assignment.startAt < :dayEnd
                    and assignment.endAt >= :dayStart
              )
              and not exists (
                  select leaveRequest.id
                  from LeaveRequest leaveRequest
                  where leaveRequest.employee.id = e.id
                    and leaveRequest.status = :leaveStatus
                    and leaveRequest.startDate <= :workDate
                    and leaveRequest.endDate >= :workDate
              )
            """)
    long countExpectedStandardEmployeesInScope(
            @Param("organizationId") UUID organizationId,
            @Param("employeeStatus") EmployeeStatus employeeStatus,
            @Param("workModes") Collection<EmployeeWorkMode> workModes,
            @Param("leaveStatus") LeaveStatus leaveStatus,
            @Param("workDate") LocalDate workDate,
            @Param("dayStart") java.time.LocalDateTime dayStart,
            @Param("dayEnd") java.time.LocalDateTime dayEnd,
            @Param("branchId") UUID branchId,
            @Param("departmentId") UUID departmentId,
            @Param("employeeId") UUID employeeId
    );

    long countByOrganizationIdAndHireDateBetween(
            UUID organizationId,
            LocalDate startDate,
            LocalDate endDate
    );

}
