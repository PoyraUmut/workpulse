package com.workpulse.attendance.repository;

import com.workpulse.attendance.entity.Attendance;
import com.workpulse.attendance.enums.AttendanceStatus;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.enums.EmployeeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface AttendanceRepository extends JpaRepository<Attendance, UUID> {

    boolean existsByEmployeeAndCheckOutIsNull(Employee employee);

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
