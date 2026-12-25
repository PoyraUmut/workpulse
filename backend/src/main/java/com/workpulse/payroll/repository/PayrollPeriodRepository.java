package com.workpulse.payroll.repository;

import com.workpulse.payroll.entity.PayrollPeriod;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PayrollPeriodRepository extends JpaRepository<PayrollPeriod, UUID> {

    org.springframework.data.domain.Page<PayrollPeriod> findAllByOrganization_Id(UUID organizationId, org.springframework.data.domain.Pageable pageable);


    Optional<PayrollPeriod> findByOrganization_IdAndYearAndMonth(UUID organizationId, Integer year, Integer month);

    @Modifying
    @Query(value = """
            INSERT INTO payroll_periods (
                id, organization_id, period_year, period_month, status, created_at, updated_at
            )
            VALUES (gen_random_uuid(), :organizationId, :year, :month, 'OPEN', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON CONFLICT (organization_id, period_year, period_month) DO NOTHING
            """, nativeQuery = true)
    int ensurePeriodExists(
            @Param("organizationId") UUID organizationId,
            @Param("year") Integer year,
            @Param("month") Integer month
    );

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
