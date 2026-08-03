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
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/shifts")
@RequiredArgsConstructor
public class ShiftController {

    private final ShiftService shiftService;

    @PostMapping
    public ShiftResponse create(
            @Valid @RequestBody CreateShiftRequest request
    ) {
        return shiftService.create(request);
    }

    @GetMapping
    public PageResponse<ShiftResponse> findAll(
            @ParameterObject Pageable pageable
    ) {

        return PageResponse.from(
                shiftService.findAll(pageable)
        );
    }

    @GetMapping("/{id}")
    public ShiftResponse findById(
            @PathVariable UUID id
    ) {
        return shiftService.findById(id);
    }

    @PutMapping("/{id}")
    public ShiftResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateShiftRequest request
    ) {
        return shiftService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public void delete(
            @PathVariable UUID id
    ) {
        shiftService.delete(id);
    }

}