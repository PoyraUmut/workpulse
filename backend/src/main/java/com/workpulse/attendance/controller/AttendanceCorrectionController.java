package com.workpulse.attendance.controller;

import com.workpulse.attendance.dto.request.CreateAttendanceCorrectionRequest;
import com.workpulse.attendance.dto.response.AttendanceCorrectionResponse;
import com.workpulse.attendance.service.AttendanceCorrectionService;
import com.workpulse.common.dto.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/attendance-corrections")
@RequiredArgsConstructor
public class AttendanceCorrectionController {

    private final AttendanceCorrectionService attendanceCorrectionService;

    @PostMapping
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER')")
    public AttendanceCorrectionResponse submit(
            @Valid @RequestBody CreateAttendanceCorrectionRequest request
    ) {
        return attendanceCorrectionService.submit(request);
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER')")
    public PageResponse<AttendanceCorrectionResponse> findMine(
            @ParameterObject Pageable pageable
    ) {
        return PageResponse.from(attendanceCorrectionService.findMine(pageable));
    }

    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public PageResponse<AttendanceCorrectionResponse> findPending(
            @ParameterObject Pageable pageable
    ) {
        return PageResponse.from(attendanceCorrectionService.findPending(pageable));
    }

    @PostMapping("/{requestId}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public AttendanceCorrectionResponse approve(
            @PathVariable UUID requestId,
            @RequestParam(required = false) String decisionNote
    ) {
        return attendanceCorrectionService.approve(requestId, decisionNote);
    }

    @PostMapping("/{requestId}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public AttendanceCorrectionResponse reject(
            @PathVariable UUID requestId,
            @RequestParam(required = false) String decisionNote
    ) {
        return attendanceCorrectionService.reject(requestId, decisionNote);
    }
}