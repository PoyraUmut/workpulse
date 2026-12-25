package com.workpulse.payroll.repository;

import com.workpulse.payroll.entity.PayrollLegalParameter;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface PayrollLegalParameterRepository extends JpaRepository<PayrollLegalParameter, UUID> {
    Optional<PayrollLegalParameter> findFirstByEffectiveFromLessThanEqualAndEffectiveToGreaterThanEqualOrderByEffectiveFromDesc(
            LocalDate date, LocalDate effectiveFrom
    );
}
