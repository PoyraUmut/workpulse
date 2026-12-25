package com.workpulse.payroll.controller;

import com.workpulse.payroll.dto.request.CreateEmployeeSalaryHistoryRequest;
import com.workpulse.payroll.dto.response.EmployeeSalaryHistoryResponse;
import com.workpulse.payroll.service.impl.EmployeeSalaryHistoryServiceImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payrolls/employees/{employeeId}/salary-history")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class EmployeeSalaryHistoryController {

    private final EmployeeSalaryHistoryServiceImpl salaryHistoryService;

    @GetMapping
    public List<EmployeeSalaryHistoryResponse> findForEmployee(@PathVariable UUID employeeId) {
        return salaryHistoryService.findForEmployee(employeeId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeSalaryHistoryResponse create(
            @PathVariable UUID employeeId,
            @Valid @RequestBody CreateEmployeeSalaryHistoryRequest request
    ) {
        return salaryHistoryService.create(employeeId, request);
    }
}
