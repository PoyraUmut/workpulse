package com.workpulse.role.service;

import com.workpulse.role.dto.request.CreateRoleRequest;
import com.workpulse.role.dto.request.UpdateRoleRequest;
import com.workpulse.role.dto.response.RoleResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface RoleService {

    RoleResponse create(CreateRoleRequest request);

    Page<RoleResponse> findAll(Pageable pageable);

    RoleResponse findById(UUID id);

    RoleResponse update(UUID id, UpdateRoleRequest request);

    void delete(UUID id);

}