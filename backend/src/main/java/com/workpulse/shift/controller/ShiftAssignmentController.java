package com.workpulse.shift.controller;

import com.workpulse.common.dto.PageResponse;
import com.workpulse.shift.dto.request.CreateShiftAssignmentRequest;
import com.workpulse.shift.dto.response.ShiftAssignmentResponse;
import com.workpulse.shift.service.ShiftAssignmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/shift-assignments")
@RequiredArgsConstructor
public class ShiftAssignmentController {

    private final ShiftAssignmentService shiftAssignmentService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public List<ShiftAssignmentResponse> assign(
            @Valid @RequestBody CreateShiftAssignmentRequest request
    ) {
        return shiftAssignmentService.assign(request);
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE')")
    public PageResponse<ShiftAssignmentResponse> findMine(
            @ParameterObject Pageable pageable
    ) {
        return PageResponse.from(shiftAssignmentService.findMine(pageable));
    }

    @GetMapping("/employee/{employeeId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public PageResponse<ShiftAssignmentResponse> findForEmployee(
            @PathVariable UUID employeeId,
            @ParameterObject Pageable pageable
    ) {
        return PageResponse.from(shiftAssignmentService.findForEmployee(employeeId, pageable));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<ShiftAssignmentResponse> findAll(
            @ParameterObject Pageable pageable
    ) {
        return PageResponse.from(shiftAssignmentService.findAll(pageable));
    }
}