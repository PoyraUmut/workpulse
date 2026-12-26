package com.workpulse.leave.repository;

import com.workpulse.leave.entity.LeaveRequest;
import com.workpulse.leave.enums.LeaveStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface LeaveRepository extends JpaRepository<LeaveRequest, UUID> {

    @EntityGraph(attributePaths = "employee")
    Page<LeaveRequest> findAllByEmployeeOrganizationId(
            UUID organizationId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "employee")
    Page<LeaveRequest> findAllByEmployee_Manager_IdAndEmployee_Organization_Id(UUID managerId, UUID organizationId, Pageable pageable);

    @EntityGraph(attributePaths = "employee")
    Page<LeaveRequest> findAllByEmployee_IdAndEmployee_Organization_Id(
            UUID employeeId,
            UUID organizationId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "employee")
    Optional<LeaveRequest> findByIdAndEmployeeOrganizationId(
            UUID id,
            UUID organizationId
    );

    @EntityGraph(attributePaths = "employee")
    java.util.List<LeaveRequest> findAllByEmployeeOrganizationIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            UUID organizationId,
            LeaveStatus status,
            LocalDate endDate,
            LocalDate startDate
    );

    boolean existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            UUID employeeId,
            Collection<LeaveStatus> statuses,
            LocalDate endDate,
            LocalDate startDate
    );

    long countByStatus(LeaveStatus status);

    long countByEmployeeOrganizationIdAndStatus(
            UUID organizationId,
            LeaveStatus status
    );

    long countByEmployeeOrganizationId(UUID organizationId);
}