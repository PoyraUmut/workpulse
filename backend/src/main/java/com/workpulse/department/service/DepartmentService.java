package com.workpulse.department.service;

import com.workpulse.department.dto.request.CreateDepartmentRequest;
import com.workpulse.department.dto.response.DepartmentResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface DepartmentService {

    DepartmentResponse create(CreateDepartmentRequest request);

    Page<DepartmentResponse> findAll(Pageable pageable);

}