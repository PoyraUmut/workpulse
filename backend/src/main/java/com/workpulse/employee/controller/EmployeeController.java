package com.workpulse.employee.controller;

import com.workpulse.common.dto.PageResponse;
import com.workpulse.employee.dto.request.CreateEmployeeRequest;
import com.workpulse.employee.dto.request.UpdateEmployeeRequest;
import com.workpulse.employee.dto.response.EmployeeResponse;
import com.workpulse.employee.dto.response.ManagerTeamMemberResponse;
import com.workpulse.employee.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/employees")
@RequiredArgsConstructor
@Tag(
        name = "Employee",
        description = "Employee management endpoints"
)
public class EmployeeController {

    private final EmployeeService employeeService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new employee")
    public EmployeeResponse create(
            @Valid @RequestBody CreateEmployeeRequest request
    ) {
        return employeeService.create(request);
    }

    @GetMapping
    @Operation(summary = "Get employees with pagination")
    public PageResponse<EmployeeResponse> findAll(Pageable pageable) {

        return PageResponse.from(
                employeeService.findAll(pageable)
        );
    }


    @GetMapping("/my-team")
    @PreAuthorize("hasRole('MANAGER')")
    @Operation(summary = "Get the authenticated manager's team without compensation data")
    public PageResponse<ManagerTeamMemberResponse> findMyTeam(Pageable pageable) {
        return PageResponse.from(employeeService.findMyTeam(pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get employee by id")
    public EmployeeResponse findById(@PathVariable UUID id) {
        return employeeService.findById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update employee")
    public EmployeeResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateEmployeeRequest request
    ) {
        return employeeService.update(id, request);
    }

    @PatchMapping("/{id}/offboard")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Offboard employee and disable account access")
    public void offboard(@PathVariable UUID id) {
        employeeService.offboard(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete employee")
    public void delete(@PathVariable UUID id) {
        employeeService.delete(id);
    }

}