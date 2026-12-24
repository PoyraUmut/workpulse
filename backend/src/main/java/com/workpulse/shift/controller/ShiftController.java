package com.workpulse.shift.controller;

import com.workpulse.common.dto.PageResponse;
import com.workpulse.shift.dto.request.CreateShiftRequest;
import com.workpulse.shift.dto.request.UpdateShiftRequest;
import com.workpulse.shift.dto.response.ShiftResponse;
import com.workpulse.shift.service.ShiftService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/shifts")
@RequiredArgsConstructor
public class ShiftController {

    private final ShiftService shiftService;

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','MANAGER')")
    public ShiftResponse create(
            @Valid @RequestBody CreateShiftRequest request
    ) {
        return shiftService.create(request);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','MANAGER','EMPLOYEE')")
    public PageResponse<ShiftResponse> findAll(
            @ParameterObject Pageable pageable
    ) {

        return PageResponse.from(
                shiftService.findAll(pageable)
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','MANAGER','EMPLOYEE')")
    public ShiftResponse findById(
            @PathVariable UUID id
    ) {
        return shiftService.findById(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','MANAGER')")
    public ShiftResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateShiftRequest request
    ) {
        return shiftService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN','MANAGER')")
    public void delete(
            @PathVariable UUID id
    ) {
        shiftService.delete(id);
    }

}