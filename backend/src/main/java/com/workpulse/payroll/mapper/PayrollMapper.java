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
        response.setGrossSalary(payroll.getGrossSalary());
        response.setNetSalary(payroll.getNetSalary());
        response.setComponents(List.of(
                new PayrollComponentResponse("BASE_SALARY", "Temel ücret", "EARNING", payroll.getBaseSalary()),
                new PayrollComponentResponse("OVERTIME", "Fazla mesai", "EARNING", payroll.getOvertimePayment()),
                new PayrollComponentResponse("BONUS", "Prim / bonus", "EARNING", payroll.getBonus()),
                new PayrollComponentResponse("MEAL_ALLOWANCE", "Yemek yardımı", "EARNING", payroll.getMealAllowance()),
                new PayrollComponentResponse("TRANSPORT_ALLOWANCE", "Yol yardımı", "EARNING", payroll.getTransportAllowance()),
                new PayrollComponentResponse("DEDUCTION", "Kesinti", "DEDUCTION", payroll.getDeduction())
        ));
        response.setStatus(payroll.getStatus());
        response.setPaymentDate(payroll.getPaymentDate());

        return response;
    }

}