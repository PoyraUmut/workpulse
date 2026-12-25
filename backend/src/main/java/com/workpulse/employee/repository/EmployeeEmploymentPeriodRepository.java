package com.workpulse.employee.repository;

import com.workpulse.employee.entity.EmployeeEmploymentPeriod;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Lock;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmployeeEmploymentPeriodRepository extends JpaRepository<EmployeeEmploymentPeriod, UUID> {

    @Query("select count(distinct period.employee.id) from EmployeeEmploymentPeriod period "
            + "where period.organization.id = :organizationId and period.startDate <= :periodDate "
            + "and (period.current = true or (period.endDate is not null "
            + "and period.endDateEstimated = false and period.endDate >= :periodDate))")
    long countEmployeesEmployedOnDate(
            @Param("organizationId") UUID organizationId,
            @Param("periodDate") LocalDate periodDate
    );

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
