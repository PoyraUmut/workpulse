package com.workpulse.leave.controller;

import com.workpulse.common.dto.PageResponse;
import com.workpulse.leave.dto.request.CreateLeaveRequest;
import com.workpulse.leave.dto.request.CreateOwnLeaveRequest;
import com.workpulse.leave.dto.request.AdjustLeaveBalanceRequest;
import com.workpulse.leave.dto.response.LeaveResponse;
import com.workpulse.leave.service.LeaveService;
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
@RequestMapping("/api/v1/leaves")
@RequiredArgsConstructor
@Tag(name = "Leave Management", description = "Leave request management APIs")
public class LeaveController {

    private final LeaveService leaveService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    @Operation(summary = "Create leave request")
    public LeaveResponse create(
            @Valid @RequestBody CreateLeaveRequest request
    ) {
        return leaveService.create(request);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER')")
    @Operation(summary = "Get all leave requests")
    public PageResponse<LeaveResponse> findAll(
            @ParameterObject Pageable pageable
    ) {

        return PageResponse.from(
                leaveService.findAll(pageable)
        );
    }

    @PostMapping("/me")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('EMPLOYEE')")
    @Operation(summary = "Submit own leave request")
    public LeaveResponse createForCurrentEmployee(
            @Valid @RequestBody CreateOwnLeaveRequest request
    ) {
        return leaveService.createForCurrentEmployee(request);
    }

    @PostMapping("/employees/{employeeId}/balance-adjustments")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Adjust an employee annual leave balance")
    public com.workpulse.leave.dto.response.LeaveBalanceResponse adjustBalance(
            @PathVariable UUID employeeId,
            @Valid @RequestBody AdjustLeaveBalanceRequest request
    ) {
        return leaveService.adjustBalance(employeeId, request);
    }

    @GetMapping("/me/balance")
    @PreAuthorize("hasRole('EMPLOYEE')")
    @Operation(summary = "Get current annual leave balance")
    public com.workpulse.leave.dto.response.LeaveBalanceResponse getCurrentBalance() {
        return leaveService.getCurrentBalance();
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('EMPLOYEE')")
    @Operation(summary = "Get own leave requests")
    public PageResponse<LeaveResponse> findForCurrentEmployee(
            @ParameterObject Pageable pageable
    ) {
        return PageResponse.from(
                leaveService.findForCurrentEmployee(pageable)
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER')")
    @Operation(summary = "Get leave request by id")
    public LeaveResponse findById(
            @PathVariable UUID id
    ) {
        return leaveService.findById(id);
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER')")
    @Operation(summary = "Approve leave request")
    public LeaveResponse approve(
            @PathVariable UUID id
    ) {
        return leaveService.approve(id);
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasRole('EMPLOYEE')")
    @Operation(summary = "Cancel own future leave request")
    public LeaveResponse cancelOwn(@PathVariable UUID id) {
        return leaveService.cancelOwn(id);
    }

    @PutMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN', 'MANAGER')")
    @Operation(summary = "Reject leave request")
    public LeaveResponse reject(
            @PathVariable UUID id
    ) {
        return leaveService.reject(id);
    }

}