package com.workpulse.payroll.repository;

import com.workpulse.payroll.entity.PayrollAdjustment;
import com.workpulse.payroll.enums.PayrollAdjustmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PayrollAdjustmentRepository extends JpaRepository<PayrollAdjustment, UUID> {

    Optional<PayrollAdjustment> findByIdAndOrganization_Id(UUID id, UUID organizationId);

    List<PayrollAdjustment> findAllByOriginalPayroll_IdAndOrganization_IdOrderByCreatedAtDesc(
            UUID originalPayrollId, UUID organizationId
    );

    List<PayrollAdjustment> findAllByEmployee_IdAndOrganization_IdAndAdjustmentPeriodAndStatusAndAppliedPayrollIsNull(
            UUID employeeId, UUID organizationId, LocalDate adjustmentPeriod, PayrollAdjustmentStatus status
    );
}
