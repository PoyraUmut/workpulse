package com.workpulse.employee.service;

import com.workpulse.employee.dto.request.CreateEmployeeRequest;
import com.workpulse.employee.dto.response.EmployeeResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface EmployeeService {

    EmployeeResponse create(CreateEmployeeRequest request);

    Page<EmployeeResponse> findAll(Pageable pageable);

}