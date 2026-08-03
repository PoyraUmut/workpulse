package com.workpulse.holiday.controller;

import com.workpulse.common.dto.PageResponse;
import com.workpulse.holiday.dto.request.CreateHolidayRequest;
import com.workpulse.holiday.dto.request.UpdateHolidayRequest;
import com.workpulse.holiday.dto.response.HolidayResponse;
import com.workpulse.holiday.service.HolidayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/holidays")
@RequiredArgsConstructor
@Tag(name = "Holiday", description = "Holiday Management APIs")
public class HolidayController {

    private final HolidayService holidayService;

    @PostMapping
    @Operation(summary = "Create holiday")
    public HolidayResponse create(
            @Valid @RequestBody CreateHolidayRequest request
    ) {

        return holidayService.create(request);
    }

    @GetMapping
    @Operation(summary = "Get all holidays")
    public PageResponse<HolidayResponse> findAll(
            @ParameterObject Pageable pageable
    ) {

        return PageResponse.from(
                holidayService.findAll(pageable)
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get holiday by id")
    public HolidayResponse findById(
            @PathVariable UUID id
    ) {

        return holidayService.findById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update holiday")
    public HolidayResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateHolidayRequest request
    ) {

        return holidayService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete holiday")
    public void delete(
            @PathVariable UUID id
    ) {

        holidayService.delete(id);
    }

}