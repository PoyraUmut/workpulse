package com.workpulse.payroll.repository;

import com.workpulse.payroll.entity.Payroll;
import com.workpulse.payroll.enums.PayrollStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface PayrollRepository extends JpaRepository<Payroll, UUID> {

    long countByEmployeeOrganizationId(UUID organizationId);

    long countByEmployee_Organization_IdAndPayrollPeriodBetween(
            UUID organizationId,
            LocalDate startDate,
            LocalDate endDate
    );

    long countByEmployee_Organization_IdAndPayrollPeriodBetweenAndStatus(
            UUID organizationId,
            LocalDate startDate,
            LocalDate endDate,
            PayrollStatus status
    );
    boolean existsByEmployeeIdAndPayrollPeriod(
            UUID employeeId,
            LocalDate payrollPeriod
    );

    @EntityGraph(attributePaths = {"employee", "statutorySnapshot"})
    Optional<Payroll> findByEmployeeIdAndPayrollPeriodAndEmployeeOrganizationId(
            UUID employeeId,
            LocalDate payrollPeriod,
            UUID organizationId
    );

    @EntityGraph(attributePaths = {"employee", "statutorySnapshot"})
    Page<Payroll> findAllByEmployeeOrganizationId(
            UUID organizationId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"employee", "statutorySnapshot"})
    Page<Payroll> findAllByEmployeeIdAndEmployeeOrganizationId(
            UUID employeeId,
            UUID organizationId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"employee", "statutorySnapshot"})
    Optional<Payroll> findByIdAndEmployeeOrganizationId(
            UUID payrollId,
            UUID organizationId
    );

    @Query("""
        SELECT COALESCE(SUM(p.netSalary), 0)
        FROM Payroll p
        WHERE p.employee.organization.id = :organizationId
          AND YEAR(p.payrollPeriod) = :year
          AND MONTH(p.payrollPeriod) = :month
        """)
    BigDecimal getMonthlyPayrollTotal(
            @Param("organizationId") UUID organizationId,
            @Param("year") int year,
            @Param("month") int month
    );

    @Query("""
    SELECT COALESCE(SUM(p.netSalary), 0)
    FROM Payroll p
    WHERE p.employee.organization.id = :organizationId
    """)
    BigDecimal getTotalNetSalary(@Param("organizationId") UUID organizationId);

    @Query("""
    SELECT COALESCE(AVG(p.netSalary), 0)
    FROM Payroll p
    WHERE p.employee.organization.id = :organizationId
    """)
    BigDecimal getAverageNetSalary(@Param("organizationId") UUID organizationId);

    @Query("""
    SELECT COALESCE(MAX(p.netSalary), 0)
    FROM Payroll p
    WHERE p.employee.organization.id = :organizationId
    """)
    BigDecimal getHighestNetSalary(@Param("organizationId") UUID organizationId);

    @Query(value = """
SELECT COALESCE(MIN(net_salary), 0)
FROM payrolls p
JOIN employees e ON e.id = p.employee_id
WHERE e.organization_id = :organizationId
""", nativeQuery = true)
    BigDecimal getLowestNetSalary(@Param("organizationId") UUID organizationId);
}