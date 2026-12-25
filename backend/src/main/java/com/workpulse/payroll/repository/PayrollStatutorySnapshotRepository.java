package com.workpulse.payroll.repository;

import com.workpulse.payroll.entity.PayrollStatutorySnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import java.util.Optional;

public interface PayrollStatutorySnapshotRepository extends JpaRepository<PayrollStatutorySnapshot, UUID> {

    Optional<PayrollStatutorySnapshot> findByPayroll_Id(UUID payrollId);

    @Query("""
        SELECT COALESCE(SUM(s.incomeTaxBase), 0)
        FROM PayrollStatutorySnapshot s
        WHERE s.payroll.employee.id = :employeeId
          AND s.payroll.payrollPeriod >= :yearStart
          AND s.payroll.payrollPeriod < :periodStart
        """)
    BigDecimal sumPriorIncomeTaxBase(
            @Param("employeeId") UUID employeeId,
            @Param("yearStart") LocalDate yearStart,
            @Param("periodStart") LocalDate periodStart
    );

    @Query("""
        SELECT COALESCE(SUM(s.incomeTaxBeforeExemption), 0)
        FROM PayrollStatutorySnapshot s
        WHERE s.payroll.employee.id = :employeeId
          AND s.payroll.payrollPeriod >= :yearStart
          AND s.payroll.payrollPeriod < :periodStart
        """)
    BigDecimal sumPriorIncomeTaxBeforeExemption(
            @Param("employeeId") UUID employeeId,
            @Param("yearStart") LocalDate yearStart,
            @Param("periodStart") LocalDate periodStart
    );

    @Query("""
        SELECT COALESCE(SUM(s.incomeTax), 0)
        FROM PayrollStatutorySnapshot s
        WHERE s.payroll.employee.id = :employeeId
          AND s.payroll.payrollPeriod >= :yearStart
          AND s.payroll.payrollPeriod < :periodStart
        """)
    BigDecimal sumPriorIncomeTax(
            @Param("employeeId") UUID employeeId,
            @Param("yearStart") LocalDate yearStart,
            @Param("periodStart") LocalDate periodStart
    );

    @Query("""
        SELECT COALESCE(SUM(s.minimumWageIncomeTaxExemption), 0)
        FROM PayrollStatutorySnapshot s
        WHERE s.payroll.employee.id = :employeeId
          AND s.payroll.payrollPeriod >= :yearStart
          AND s.payroll.payrollPeriod < :periodStart
        """)
    BigDecimal sumPriorMinimumWageIncomeTaxExemption(
            @Param("employeeId") UUID employeeId,
            @Param("yearStart") LocalDate yearStart,
            @Param("periodStart") LocalDate periodStart
    );

    @Query("""
        SELECT COALESCE(SUM(s.incomeTaxBase), 0)
        FROM PayrollStatutorySnapshot s
        WHERE s.payroll.employee.id = :employeeId
          AND s.payroll.payrollPeriod >= :yearStart
          AND s.payroll.payrollPeriod < :periodStart
        """)
    BigDecimal sumPriorBaseForTaxYear(
            @Param("employeeId") UUID employeeId,
            @Param("yearStart") LocalDate yearStart,
            @Param("periodStart") LocalDate periodStart
    );
    @Query("""
        SELECT COALESCE(SUM(s.minimumWageIncomeTaxBase), 0)
        FROM PayrollStatutorySnapshot s
        WHERE s.payroll.employee.id = :employeeId
          AND s.payroll.payrollPeriod >= :yearStart
          AND s.payroll.payrollPeriod < :periodStart
        """)
    BigDecimal sumPriorMinimumWageIncomeTaxBase(
            @Param("employeeId") UUID employeeId,
            @Param("yearStart") LocalDate yearStart,
            @Param("periodStart") LocalDate periodStart
    );

    @Query("""
        SELECT COUNT(s)
        FROM PayrollStatutorySnapshot s
        WHERE s.payroll.employee.id = :employeeId
          AND s.payroll.payrollPeriod >= :yearStart
          AND s.payroll.payrollPeriod < :periodStart
        """)
    long countPriorSnapshots(
            @Param("employeeId") UUID employeeId,
            @Param("yearStart") LocalDate yearStart,
            @Param("periodStart") LocalDate periodStart
    );

}
