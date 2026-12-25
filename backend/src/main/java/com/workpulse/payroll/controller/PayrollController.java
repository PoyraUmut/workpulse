package com.workpulse.payroll.controller;

import com.workpulse.common.dto.PageResponse;
import com.workpulse.payroll.dto.request.CreatePayrollRequest;
import com.workpulse.payroll.dto.response.PayrollResponse;
import com.workpulse.payroll.dto.response.PayrollPeriodResponse;
import com.workpulse.payroll.dto.request.CreatePayrollAdjustmentRequest;
import com.workpulse.payroll.dto.response.PayrollAdjustmentResponse;
import java.util.List;
import com.workpulse.payroll.service.PayrollService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payrolls")
@RequiredArgsConstructor
@Tag(name = "Payroll", description = "Payroll Management APIs")
public class PayrollController {

    private final PayrollService payrollService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN')")
    @Operation(summary = "Create payroll")
    public PayrollResponse create(
            @Valid @RequestBody CreatePayrollRequest request
    ) {
        return payrollService.create(request);
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER')")
    @Operation(summary = "Get current employee payrolls")
    public PageResponse<PayrollResponse> getMine(
            @ParameterObject Pageable pageable
    ) {
        return PageResponse.from(payrollService.getMine(pageable));
    }

    @GetMapping("/{payrollId}")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @Operation(summary = "Get payroll by id")
    public PayrollResponse getById(
            @PathVariable UUID payrollId
    ) {
        return payrollService.getById(payrollId);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN')")
    @Operation(summary = "Get all payrolls")
    public PageResponse<PayrollResponse> getAll(
            @ParameterObject Pageable pageable
    ) {

        return PageResponse.from(
                payrollService.getAll(pageable)
        );
    }

    @GetMapping("/periods/{year}/{month}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get payroll period status")
    public PayrollPeriodResponse getPeriodStatus(
            @PathVariable int year,
            @PathVariable int month
    ) {
        return payrollService.getPeriodStatus(year, month);
    }

    @PostMapping("/periods/{year}/{month}/close")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Close a fully paid payroll period")
    public PayrollPeriodResponse closePeriod(
            @PathVariable int year,
            @PathVariable int month
    ) {
        return payrollService.closePeriod(year, month);
    }

    @PostMapping("/{payrollId}/approve")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @Operation(summary = "Approve payroll")
    public PayrollResponse approve(
            @PathVariable UUID payrollId
    ) {
        return payrollService.approve(payrollId);
    }

    @GetMapping("/{payrollId}/adjustments")
    @PreAuthorize("hasRole('ADMIN')")
    public List<PayrollAdjustmentResponse> getAdjustments(@PathVariable UUID payrollId) {
        return payrollService.getAdjustments(payrollId);
    }

    @PostMapping("/{payrollId}/adjustments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public PayrollAdjustmentResponse createAdjustment(
            @PathVariable UUID payrollId,
            @Valid @RequestBody CreatePayrollAdjustmentRequest request
    ) {
        return payrollService.createAdjustment(payrollId, request);
    }

    @PostMapping("/adjustments/{adjustmentId}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public PayrollAdjustmentResponse approveAdjustment(@PathVariable UUID adjustmentId) {
        return payrollService.approveAdjustment(adjustmentId);
    }

    @PostMapping("/adjustments/{adjustmentId}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public PayrollAdjustmentResponse rejectAdjustment(@PathVariable UUID adjustmentId) {
        return payrollService.rejectAdjustment(adjustmentId);
    }

    @PostMapping("/{payrollId}/pay")
    @PreAuthorize("hasAnyRole('ADMIN')")
    @Operation(summary = "Mark payroll as paid")
    public PayrollResponse pay(
            @PathVariable UUID payrollId
    ) {
        return payrollService.pay(payrollId);
    }

}