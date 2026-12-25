package com.workpulse.employee.repository;

import com.workpulse.employee.entity.EmployeeAssignmentHistory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmployeeAssignmentHistoryRepository extends JpaRepository<EmployeeAssignmentHistory, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<EmployeeAssignmentHistory> findFirstByEmployee_IdAndOrganization_IdAndCurrentTrue(
            UUID employeeId,
            UUID organizationId
    );

    @EntityGraph(attributePaths = {"branch", "department", "manager"})
    List<EmployeeAssignmentHistory> findAllByEmployee_IdAndOrganization_IdOrderByEffectiveFromDesc(
            UUID employeeId,
            UUID organizationId
    );
}
