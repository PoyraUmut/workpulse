package com.workpulse.payroll.controller;

import com.workpulse.common.dto.PageResponse;
import com.workpulse.payroll.dto.request.CreatePayrollRequest;
import com.workpulse.payroll.dto.response.PayrollResponse;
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
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','MANAGER')")
    @Operation(summary = "Create payroll")
    public PayrollResponse create(
            @Valid @RequestBody CreatePayrollRequest request
    ) {
        return payrollService.create(request);
    }

    @GetMapping("/{payrollId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','MANAGER')")
    @Operation(summary = "Get payroll by id")
    public PayrollResponse getById(
            @PathVariable UUID payrollId
    ) {
        return payrollService.getById(payrollId);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','MANAGER')")
    @Operation(summary = "Get all payrolls")
    public PageResponse<PayrollResponse> getAll(
            @ParameterObject Pageable pageable
    ) {

        return PageResponse.from(
                payrollService.getAll(pageable)
        );
    }

    @PostMapping("/{payrollId}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Operation(summary = "Approve payroll")
    public PayrollResponse approve(
            @PathVariable UUID payrollId
    ) {
        return payrollService.approve(payrollId);
    }

    @PostMapping("/{payrollId}/pay")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Operation(summary = "Mark payroll as paid")
    public PayrollResponse pay(
            @PathVariable UUID payrollId
    ) {
        return payrollService.pay(payrollId);
    }

}