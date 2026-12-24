package com.workpulse.attendance.controller;

import com.workpulse.attendance.dto.request.CheckInRequest;
import com.workpulse.attendance.dto.request.CheckOutRequest;
import com.workpulse.attendance.dto.request.RecoverAttendanceRequest;
import com.workpulse.attendance.dto.response.AttendanceResponse;
import com.workpulse.attendance.service.AttendanceService;
import com.workpulse.common.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/attendance")
@RequiredArgsConstructor
@Tag(name = "Attendance", description = "Attendance Management APIs")
public class AttendanceController {

    private final AttendanceService attendanceService;

    @PostMapping("/check-in")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','EMPLOYEE')")
    @Operation(summary = "Employee check-in")
    public AttendanceResponse checkIn(
            @Valid @RequestBody CheckInRequest request
    ) {

        return attendanceService.checkIn(request);
    }

    @PostMapping("/check-out")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER','EMPLOYEE')")
    @Operation(summary = "Employee check-out")
    public AttendanceResponse checkOut(
            @Valid @RequestBody CheckOutRequest request
    ) {

        return attendanceService.checkOut(request);
    }

    @PostMapping("/mine/check-in")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('MANAGER','EMPLOYEE')")
    @Operation(summary = "Check in the current employee")
    public AttendanceResponse checkInMine() {
        return attendanceService.checkInForCurrentEmployee();
    }

    @PostMapping("/mine/check-out")
    @PreAuthorize("hasAnyRole('MANAGER','EMPLOYEE')")
    @Operation(summary = "Check out the current employee")
    public AttendanceResponse checkOutMine() {
        return attendanceService.checkOutForCurrentEmployee();
    }

    @PostMapping("/mine/break/start")
    @PreAuthorize("hasAnyRole('MANAGER','EMPLOYEE')")
    @Operation(summary = "Start a break for the current employee")
    public AttendanceResponse startBreakMine() {
        return attendanceService.startBreakForCurrentEmployee();
    }

    @PostMapping("/mine/break/end")
    @PreAuthorize("hasAnyRole('MANAGER','EMPLOYEE')")
    @Operation(summary = "End a break for the current employee")
    public AttendanceResponse endBreakMine() {
        return attendanceService.endBreakForCurrentEmployee();
    }

    @PostMapping("/{attendanceId}/recover")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    @Operation(summary = "Recover an open attendance record with verified times")
    public AttendanceResponse recoverOpenAttendance(
            @PathVariable java.util.UUID attendanceId,
            @Valid @RequestBody RecoverAttendanceRequest request
    ) {
        return attendanceService.recoverOpenAttendance(attendanceId, request);
    }

    @PostMapping("/{attendanceId}/overtime/approve")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    @Operation(summary = "Approve employee overtime")
    public AttendanceResponse approveOvertime(@PathVariable java.util.UUID attendanceId) {
        return attendanceService.approveOvertime(attendanceId);
    }

    @PostMapping("/{attendanceId}/overtime/reject")
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    @Operation(summary = "Reject employee overtime")
    public AttendanceResponse rejectOvertime(@PathVariable java.util.UUID attendanceId) {
        return attendanceService.rejectOvertime(attendanceId);
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER')")
    @Operation(summary = "Get current employee attendance records")
    public PageResponse<AttendanceResponse> findMine(@ParameterObject Pageable pageable) {
        return PageResponse.from(attendanceService.findForCurrentEmployee(pageable));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    @Operation(summary = "Get attendance records")
    public PageResponse<AttendanceResponse> findAll(
            @ParameterObject Pageable pageable
    ) {

        return PageResponse.from(
                attendanceService.findAll(pageable)
        );
    }

}