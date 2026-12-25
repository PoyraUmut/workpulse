package com.workpulse.payroll.service;

import com.workpulse.payroll.dto.request.CreatePayrollRequest;
import com.workpulse.payroll.dto.response.PayrollResponse;
import com.workpulse.payroll.dto.response.PayrollPeriodResponse;
import com.workpulse.payroll.dto.request.CreatePayrollAdjustmentRequest;
import com.workpulse.payroll.dto.response.PayrollAdjustmentResponse;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface PayrollService {

    PayrollResponse create(CreatePayrollRequest request);

    PayrollResponse getById(UUID payrollId);

    Page<PayrollResponse> getAll(Pageable pageable);

    Page<PayrollResponse> getMine(Pageable pageable);

    PayrollResponse approve(UUID payrollId);

    PayrollResponse pay(UUID payrollId);

    PayrollPeriodResponse getPeriodStatus(int year, int month);

    PayrollPeriodResponse closePeriod(int year, int month);

    List<PayrollAdjustmentResponse> getAdjustments(UUID payrollId);

    PayrollAdjustmentResponse createAdjustment(UUID payrollId, CreatePayrollAdjustmentRequest request);

    PayrollAdjustmentResponse approveAdjustment(UUID adjustmentId);

    PayrollAdjustmentResponse rejectAdjustment(UUID adjustmentId);

}