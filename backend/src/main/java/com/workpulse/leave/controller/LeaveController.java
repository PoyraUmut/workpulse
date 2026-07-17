package com.workpulse.leave.controller;

import com.workpulse.leave.dto.request.CreateLeaveRequest;
import com.workpulse.leave.dto.response.LeaveResponse;
import com.workpulse.leave.service.LeaveService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/leaves")
@RequiredArgsConstructor
public class LeaveController {

    private final LeaveService leaveService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LeaveResponse create(
            @Valid @RequestBody CreateLeaveRequest request
    ) {
        return leaveService.create(request);
    }

    @GetMapping
    public Page<LeaveResponse> findAll(Pageable pageable) {
        return leaveService.findAll(pageable);
    }

    @GetMapping("/{id}")
    public LeaveResponse findById(@PathVariable UUID id) {
        return leaveService.findById(id);
    }

    @PutMapping("/{id}/approve")
    public LeaveResponse approve(@PathVariable UUID id) {
        return leaveService.approve(id);
    }

    @PutMapping("/{id}/reject")
    public LeaveResponse reject(@PathVariable UUID id) {
        return leaveService.reject(id);
    }

}