package com.workpulse.permission.service;

import com.workpulse.permission.dto.request.CreatePermissionRequest;
import com.workpulse.permission.dto.request.UpdatePermissionRequest;
import com.workpulse.permission.dto.response.PermissionResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface PermissionService {

    PermissionResponse create(CreatePermissionRequest request);

    Page<PermissionResponse> findAll(Pageable pageable);

    PermissionResponse findById(UUID id);

    PermissionResponse update(UUID id, UpdatePermissionRequest request);

    void delete(UUID id);

}