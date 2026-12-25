package com.workpulse.payroll.service;

import com.workpulse.payroll.dto.request.UpdateEmployeePayrollProfileRequest;
import com.workpulse.payroll.dto.response.EmployeePayrollProfileResponse;

import java.util.UUID;

public interface EmployeePayrollProfileService {
    EmployeePayrollProfileResponse get(UUID employeeId);
    EmployeePayrollProfileResponse update(UUID employeeId, UpdateEmployeePayrollProfileRequest request);
}
