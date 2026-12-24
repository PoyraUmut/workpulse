package com.workpulse.employee.repository;

import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.enums.EmployeeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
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

    long countByOrganizationIdAndHireDateBetween(
            UUID organizationId,
            LocalDate startDate,
            LocalDate endDate
    );

}
