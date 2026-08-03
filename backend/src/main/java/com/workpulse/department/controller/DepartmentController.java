package com.workpulse.department.controller;

import com.workpulse.common.dto.PageResponse;
import com.workpulse.department.dto.request.CreateDepartmentRequest;
import com.workpulse.department.dto.request.UpdateDepartmentRequest;
import com.workpulse.department.dto.response.DepartmentResponse;
import com.workpulse.department.service.DepartmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/departments")
@RequiredArgsConstructor
@Tag(
        name = "Department",
        description = "Department management endpoints"
)
public class DepartmentController {

    private final DepartmentService departmentService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new department")
    public DepartmentResponse create(
            @Valid @RequestBody CreateDepartmentRequest request
    ) {
        return departmentService.create(request);
    }

    @GetMapping
    @Operation(summary = "Get departments with pagination")
    public PageResponse<DepartmentResponse> findAll(Pageable pageable) {

        return PageResponse.from(
                departmentService.findAll(pageable)
        );
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get department by id")
    public DepartmentResponse findById(@PathVariable UUID id) {
        return departmentService.findById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update department")
    public DepartmentResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateDepartmentRequest request
    ) {
        return departmentService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete department")
    public void delete(@PathVariable UUID id) {
        departmentService.delete(id);
    }

}