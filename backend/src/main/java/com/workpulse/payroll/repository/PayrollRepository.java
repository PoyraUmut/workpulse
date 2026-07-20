package com.workpulse.payroll.repository;

import com.workpulse.payroll.entity.Payroll;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface PayrollRepository extends JpaRepository<Payroll, UUID> {

    boolean existsByEmployeeIdAndPayrollPeriod(
            UUID employeeId,
            LocalDate payrollPeriod
    );

    @EntityGraph(attributePaths = "employee")
    Optional<Payroll> findByEmployeeIdAndPayrollPeriod(
            UUID employeeId,
            LocalDate payrollPeriod
    );

    @EntityGraph(attributePaths = "employee")
    Page<Payroll> findAllByEmployeeOrganizationId(
            UUID organizationId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "employee")
    Optional<Payroll> findByIdAndEmployeeOrganizationId(
            UUID payrollId,
            UUID organizationId
    );

}