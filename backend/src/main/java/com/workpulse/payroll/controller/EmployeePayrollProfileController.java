package com.workpulse.payroll.controller;

import com.workpulse.payroll.dto.request.UpdateEmployeePayrollProfileRequest;
import com.workpulse.payroll.dto.response.EmployeePayrollProfileResponse;
import com.workpulse.payroll.service.EmployeePayrollProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payrolls/employees/{employeeId}/profile")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class EmployeePayrollProfileController {

    private final EmployeePayrollProfileService profileService;

    @GetMapping
    public EmployeePayrollProfileResponse get(@PathVariable UUID employeeId) {
        return profileService.get(employeeId);
    }

    @PutMapping
    public EmployeePayrollProfileResponse update(
            @PathVariable UUID employeeId,
            @Valid @RequestBody UpdateEmployeePayrollProfileRequest request
    ) {
        return profileService.update(employeeId, request);
    }
}
