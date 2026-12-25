package com.workpulse.payroll.repository;

import com.workpulse.payroll.entity.PayrollLegalParameter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface PayrollLegalParameterRepository extends JpaRepository<PayrollLegalParameter, UUID> {
    @Query("""
        SELECT p FROM PayrollLegalParameter p
        WHERE p.effectiveFrom <= :date
          AND (p.effectiveTo IS NULL OR p.effectiveTo >= :date)
        ORDER BY p.effectiveFrom DESC
        """)
    List<PayrollLegalParameter> findEffective(@Param("date") LocalDate date);
}
