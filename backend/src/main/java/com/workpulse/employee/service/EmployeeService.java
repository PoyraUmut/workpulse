package com.workpulse.employee.service;

import com.workpulse.employee.dto.request.CreateEmployeeRequest;
import com.workpulse.employee.dto.response.EmployeeResponse;

public interface EmployeeService {

    EmployeeResponse create(CreateEmployeeRequest request);

}