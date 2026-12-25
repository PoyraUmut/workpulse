package com.workpulse.payroll.mapper;

import com.workpulse.employee.entity.Employee;
import com.workpulse.payroll.dto.request.CreatePayrollRequest;
import com.workpulse.payroll.dto.response.PayrollResponse;
import com.workpulse.payroll.dto.response.PayrollComponentResponse;
import com.workpulse.payroll.entity.Payroll;
import com.workpulse.payroll.enums.PayrollStatus;
import java.time.YearMonth;
import java.util.List;

public final class PayrollMapper {

    private PayrollMapper() {
    }

    public static Payroll toEntity(CreatePayrollRequest request, Employee employee) {
        Payroll payroll = new Payroll();

        payroll.setEmployee(employee);
        payroll.setPayrollPeriod(YearMonth.from(request.getPayrollPeriod()).atDay(1));
        payroll.setBaseSalary(request.getBaseSalary());
        payroll.setOvertimePayment(request.getOvertimePayment());
        payroll.setBonus(request.getBonus());
        payroll.setMealAllowance(request.getMealAllowance());
        payroll.setTransportAllowance(request.getTransportAllowance());
        payroll.setDeduction(request.getDeduction());

        payroll.setStatus(PayrollStatus.PENDING);

        return payroll;
    }

    public static PayrollResponse toResponse(Payroll payroll) {
        PayrollResponse response = new PayrollResponse();

        Employee employee = payroll.getEmployee();

        response.setId(payroll.getId());
        response.setEmployeeId(employee.getId());
        response.setEmployeeName(
                employee.getFirstName() + " " + employee.getLastName()
        );

        response.setPayrollPeriod(payroll.getPayrollPeriod());
        response.setBaseSalary(payroll.getBaseSalary());
        response.setOvertimePayment(payroll.getOvertimePayment());
        response.setApprovedOvertimeMinutes(payroll.getApprovedOvertimeMinutes());
        response.setBonus(payroll.getBonus());
        response.setMealAllowance(payroll.getMealAllowance());
        response.setTransportAllowance(payroll.getTransportAllowance());
        response.setDeduction(payroll.getDeduction());
        response.setAdjustmentEarnings(payroll.getAdjustmentEarnings());
        response.setAdjustmentDeductions(payroll.getAdjustmentDeductions());
        response.setGrossSalary(payroll.getGrossSalary());
        response.setNetSalary(payroll.getNetSalary());
        List<PayrollComponentResponse> components = new java.util.ArrayList<>(List.of(
                new PayrollComponentResponse("BASE_SALARY", "Temel ücret", "EARNING", payroll.getBaseSalary()),
                new PayrollComponentResponse("OVERTIME", "Fazla mesai", "EARNING", payroll.getOvertimePayment()),
                new PayrollComponentResponse("BONUS", "Prim / bonus", "EARNING", payroll.getBonus()),
                new PayrollComponentResponse("MEAL_ALLOWANCE", "Yemek yardımı", "EARNING", payroll.getMealAllowance()),
                new PayrollComponentResponse("TRANSPORT_ALLOWANCE", "Yol yardımı", "EARNING", payroll.getTransportAllowance()),
                new PayrollComponentResponse("DEDUCTION", "Kesinti", "DEDUCTION", payroll.getDeduction())
        ));
        if (payroll.getAdjustmentEarnings() != null && payroll.getAdjustmentEarnings().compareTo(java.math.BigDecimal.ZERO) > 0) {
            components.add(new PayrollComponentResponse("ADJUSTMENT_EARNINGS", "Bordro düzeltme alacağı", "EARNING", payroll.getAdjustmentEarnings()));
        }
        if (payroll.getAdjustmentDeductions() != null && payroll.getAdjustmentDeductions().compareTo(java.math.BigDecimal.ZERO) > 0) {
            components.add(new PayrollComponentResponse("ADJUSTMENT_DEDUCTIONS", "Bordro düzeltme kesintisi", "DEDUCTION", payroll.getAdjustmentDeductions()));
        }
        if (payroll.getStatutorySnapshot() != null) {
            var statutory = payroll.getStatutorySnapshot();
            components.add(new PayrollComponentResponse("EMPLOYEE_SGK", "SGK işçi primi", "DEDUCTION", statutory.getEmployeeSgk()));
            components.add(new PayrollComponentResponse("EMPLOYEE_UNEMPLOYMENT", "İşsizlik sigortası işçi payı", "DEDUCTION", statutory.getEmployeeUnemployment()));
            components.add(new PayrollComponentResponse("INCOME_TAX", "Gelir vergisi", "DEDUCTION", statutory.getIncomeTax()));
            components.add(new PayrollComponentResponse("STAMP_TAX", "Damga vergisi", "DEDUCTION", statutory.getStampTax()));
        }
        response.setComponents(components);
        response.setStatus(payroll.getStatus());
        response.setPaymentDate(payroll.getPaymentDate());
        if (payroll.getStatutorySnapshot() != null) {
            var snapshot = payroll.getStatutorySnapshot();
            response.setStatutory(new com.workpulse.payroll.dto.response.PayrollStatutoryResponse(
                    snapshot.getWorkedDays(),
                    snapshot.getGrossEarnings(),
                    snapshot.getNonCashBenefits(),
                    snapshot.getSgkBase(),
                    snapshot.getEmployeeSgk(),
                    snapshot.getEmployeeUnemployment(),
                    snapshot.getIncomeTaxBase(),
                    snapshot.getCumulativeIncomeTaxBase(),
                    snapshot.getIncomeTaxBeforeExemption(),
                    snapshot.getMinimumWageIncomeTaxExemption(),
                    snapshot.getIncomeTax(),
                    snapshot.getStampTaxBeforeExemption(),
                    snapshot.getMinimumWageStampTaxExemption(),
                    snapshot.getStampTax(),
                    snapshot.getEmployerSgk(),
                    snapshot.getEmployerUnemployment(),
                    snapshot.getEmployerIncentiveAmount(),
                    snapshot.getEmployerTotalCost()
            ));
        }

        return response;
    }

}