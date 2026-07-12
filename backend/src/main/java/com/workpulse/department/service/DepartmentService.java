package com.workpulse.department.service;

import com.workpulse.department.dto.request.CreateDepartmentRequest;
import com.workpulse.department.dto.request.UpdateDepartmentRequest;
import com.workpulse.department.dto.response.DepartmentResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface DepartmentService {

    DepartmentResponse create(CreateDepartmentRequest request);

    Page<DepartmentResponse> findAll(Pageable pageable);

    DepartmentResponse findById(UUID id);

    DepartmentResponse update(UUID id, UpdateDepartmentRequest request);

    void delete(UUID id);

}