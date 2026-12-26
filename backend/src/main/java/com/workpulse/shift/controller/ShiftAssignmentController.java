package com.workpulse.shift.controller;

import com.workpulse.common.dto.PageResponse;
import com.workpulse.shift.dto.request.CreateShiftAssignmentRequest;
import com.workpulse.shift.dto.request.BulkCreateShiftAssignmentRequest;
import com.workpulse.shift.dto.request.UpdateShiftAssignmentRequest;
import com.workpulse.shift.dto.response.ShiftAssignmentResponse;
import com.workpulse.shift.service.ShiftAssignmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.UUID;
import java.time.LocalDate;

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

    @PostMapping("/bulk")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public List<ShiftAssignmentResponse> assignBulk(
            @Valid @RequestBody BulkCreateShiftAssignmentRequest request
    ) {
        return shiftAssignmentService.assignBulk(request);
    }

    @PutMapping("/{assignmentId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ShiftAssignmentResponse update(
            @PathVariable UUID assignmentId,
            @Valid @RequestBody UpdateShiftAssignmentRequest request
    ) {
        return shiftAssignmentService.update(assignmentId, request);
    }

    @DeleteMapping("/{assignmentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public void cancel(@PathVariable UUID assignmentId) {
        shiftAssignmentService.cancel(assignmentId);
    }

    @GetMapping("/calendar")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public List<ShiftAssignmentResponse> findCalendar(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate
    ) {
        return shiftAssignmentService.findCalendar(startDate, endDate);
    }

    @GetMapping("/calendar/mine")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'EMPLOYEE')")
    public List<ShiftAssignmentResponse> findMyCalendar(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate
    ) {
        return shiftAssignmentService.findMyCalendar(startDate, endDate);
    }

    @GetMapping("/calendar/employee/{employeeId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public List<ShiftAssignmentResponse> findEmployeeCalendar(
            @PathVariable UUID employeeId,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate
    ) {
        return shiftAssignmentService.findCalendarForEmployee(employeeId, startDate, endDate);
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

    @GetMapping("/history")
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<ShiftAssignmentResponse> findHistory(
            @ParameterObject Pageable pageable
    ) {
        return PageResponse.from(shiftAssignmentService.findHistory(pageable));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<ShiftAssignmentResponse> findAll(
            @ParameterObject Pageable pageable
    ) {
        return PageResponse.from(shiftAssignmentService.findAll(pageable));
    }
}