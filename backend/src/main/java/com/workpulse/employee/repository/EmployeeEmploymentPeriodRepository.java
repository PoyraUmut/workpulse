package com.workpulse.employee.repository;

import com.workpulse.employee.entity.EmployeeEmploymentPeriod;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmployeeEmploymentPeriodRepository extends JpaRepository<EmployeeEmploymentPeriod, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<EmployeeEmploymentPeriod> findFirstByEmployee_IdAndOrganization_IdAndCurrentTrue(
            UUID employeeId,
            UUID organizationId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<EmployeeEmploymentPeriod> findFirstByEmployee_IdAndOrganization_IdOrderByStartDateDesc(
            UUID employeeId,
            UUID organizationId
    );

    List<EmployeeEmploymentPeriod> findAllByEmployee_IdAndOrganization_IdOrderByStartDateDesc(
            UUID employeeId,
            UUID organizationId
    );
}
