package com.workpulse.payroll.dto.response;

import com.workpulse.payroll.enums.PayrollStatus;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import java.util.List;

@Getter
@Setter
public class PayrollResponse {

    private UUID id;

    private UUID employeeId;

    private String employeeName;

    private LocalDate payrollPeriod;

    private BigDecimal baseSalary;

    private BigDecimal overtimePayment;

    private Integer approvedOvertimeMinutes;

    private BigDecimal bonus;

    private BigDecimal mealAllowance;

    private BigDecimal transportAllowance;

    private BigDecimal deduction;

    private BigDecimal adjustmentEarnings;

    private BigDecimal adjustmentDeductions;

    private BigDecimal grossSalary;

    private BigDecimal netSalary;

    private List<PayrollComponentResponse> components;

    private PayrollStatus status;

    private LocalDate paymentDate;

    private PayrollStatutoryResponse statutory;

}