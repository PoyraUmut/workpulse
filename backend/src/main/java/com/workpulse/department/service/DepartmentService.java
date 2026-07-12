package com.workpulse.department.service;

import com.workpulse.department.dto.request.CreateDepartmentRequest;
import com.workpulse.department.dto.response.DepartmentResponse;

public interface DepartmentService {

    DepartmentResponse create(CreateDepartmentRequest request);

}