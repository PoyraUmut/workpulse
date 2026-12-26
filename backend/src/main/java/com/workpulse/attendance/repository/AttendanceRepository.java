package com.workpulse.attendance.repository;

import com.workpulse.attendance.entity.Attendance;
import com.workpulse.attendance.enums.AttendanceStatus;
import com.workpulse.attendance.enums.OvertimeApprovalStatus;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.enums.EmployeeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface AttendanceRepository extends JpaRepository<Attendance, UUID> {

    boolean existsByEmployeeAndCheckOutIsNull(Employee employee);

    boolean existsByEmployeeAndWorkDate(Employee employee, LocalDate workDate);

    Optional<Attendance> findFirstByEmployeeAndCheckOutIsNullOrderByCheckInDesc(Employee employee);

    @EntityGraph(attributePaths = "employee")
    Page<Attendance> findAllByEmployeeIdAndEmployeeOrganizationId(
            UUID employeeId,
            UUID organizationId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "employee")
    Page<Attendance> findAllByEmployee_Manager_IdAndEmployee_Organization_Id(
            UUID managerId,
            UUID organizationId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "employee")
    Page<Attendance> findAllByEmployeeOrganizationId(
            UUID organizationId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "employee")
    Optional<Attendance> findByIdAndEmployeeOrganizationId(
            UUID attendanceId,
            UUID organizationId
    );

    @Query("""
            select coalesce(sum(a.overtimeMinutes), 0)
            from Attendance a
            where a.employee.id = :employeeId
              and a.employee.organization.id = :organizationId
              and a.workDate between :startDate and :endDate
              and a.overtimeApprovalStatus = :approvalStatus
              and a.checkOut is not null
            """)
    Long sumApprovedOvertimeMinutes(
            @Param("employeeId") UUID employeeId,
            @Param("organizationId") UUID organizationId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("approvalStatus") OvertimeApprovalStatus approvalStatus
    );

    long countByEmployee_IdAndEmployee_Organization_IdAndWorkDateBetweenAndCheckOutIsNotNull(
            UUID employeeId,
            UUID organizationId,
            LocalDate startDate,
            LocalDate endDate
    );

    @EntityGraph(attributePaths = "employee")
    java.util.List<Attendance> findAllByEmployeeOrganizationIdAndWorkDateBetween(
            UUID organizationId,
            LocalDate startDate,
            LocalDate endDate
    );

    long countByWorkDate(LocalDate workDate);

    long countByEmployeeOrganizationIdAndWorkDate(
            UUID organizationId,
            LocalDate workDate
    );

    long countByEmployeeOrganizationIdAndEmployeeStatusAndWorkDateAndStatus(
            UUID organizationId,
            EmployeeStatus employeeStatus,
            LocalDate workDate,
            AttendanceStatus attendanceStatus
    );
}
