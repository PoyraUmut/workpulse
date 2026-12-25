package com.workpulse.payroll.repository;

import com.workpulse.payroll.entity.EmployeeSalaryHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmployeeSalaryHistoryRepository extends JpaRepository<EmployeeSalaryHistory, UUID> {

    boolean existsByEmployee_IdAndOrganization_IdAndEffectiveFrom(
            UUID employeeId, UUID organizationId, LocalDate effectiveFrom
    );

    Optional<EmployeeSalaryHistory> findByEmployee_IdAndOrganization_IdAndEffectiveFrom(
            UUID employeeId, UUID organizationId, LocalDate effectiveFrom
    );

    Optional<EmployeeSalaryHistory> findFirstByEmployee_IdAndOrganization_IdAndEffectiveFromLessThanEqualOrderByEffectiveFromDesc(
            UUID employeeId, UUID organizationId, LocalDate effectiveFrom
    );

    List<EmployeeSalaryHistory> findAllByEmployee_IdAndOrganization_IdOrderByEffectiveFromDesc(
            UUID employeeId, UUID organizationId
    );
}
