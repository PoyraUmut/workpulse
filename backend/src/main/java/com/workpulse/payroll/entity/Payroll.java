package com.workpulse.payroll.entity;

import com.workpulse.common.entity.AuditableEntity;
import com.workpulse.employee.entity.Employee;
import com.workpulse.payroll.enums.PayrollStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import jakarta.persistence.OneToOne;

@Entity
@Table(
        name = "payrolls",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_employee_payroll_period",
                        columnNames = {"employee_id", "payrollPeriod"}
                )
        },
        indexes = {
                @Index(name = "idx_payroll_employee", columnList = "employee_id"),
                @Index(name = "idx_payroll_period", columnList = "payrollPeriod"),
                @Index(name = "idx_payroll_status", columnList = "status")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Payroll extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(nullable = false)
    private LocalDate payrollPeriod;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal baseSalary = BigDecimal.ZERO;

    @Column(nullable = false)
    private Integer approvedOvertimeMinutes = 0;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal overtimePayment = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal bonus = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal mealAllowance = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal transportAllowance = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal deduction = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal adjustmentEarnings = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal adjustmentDeductions = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal grossSalary = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal netSalary = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PayrollStatus status;

    private LocalDate paymentDate;

    @OneToOne(mappedBy = "payroll", fetch = FetchType.LAZY)
    private PayrollStatutorySnapshot statutorySnapshot;
}