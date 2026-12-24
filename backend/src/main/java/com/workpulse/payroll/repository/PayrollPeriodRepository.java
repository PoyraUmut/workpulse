package com.workpulse.payroll.repository;

import com.workpulse.payroll.entity.PayrollPeriod;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PayrollPeriodRepository extends JpaRepository<PayrollPeriod, UUID> {

    Optional<PayrollPeriod> findByOrganization_IdAndYearAndMonth(UUID organizationId, Integer year, Integer month);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p FROM PayrollPeriod p
            WHERE p.organization.id = :organizationId
              AND p.year = :year
              AND p.month = :month
            """)
    Optional<PayrollPeriod> findForUpdate(
            @Param("organizationId") UUID organizationId,
            @Param("year") Integer year,
            @Param("month") Integer month
    );
}
