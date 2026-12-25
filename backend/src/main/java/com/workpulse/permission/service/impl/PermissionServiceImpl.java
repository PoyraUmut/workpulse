package com.workpulse.permission.service.impl;

import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.permission.dto.request.CreatePermissionRequest;
import com.workpulse.permission.dto.request.UpdatePermissionRequest;
import com.workpulse.permission.dto.response.PermissionResponse;
import com.workpulse.permission.entity.Permission;
import com.workpulse.permission.mapper.PermissionMapper;
import com.workpulse.permission.repository.PermissionRepository;
import com.workpulse.permission.service.PermissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PermissionServiceImpl implements PermissionService {

    private final PermissionRepository permissionRepository;

    @Override
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public PermissionResponse create(CreatePermissionRequest request) {

        log.info("Creating permission: {}", request.getName());

        if (permissionRepository.existsByName(request.getName())) {

            log.warn("Permission creation failed. Name already exists: {}", request.getName());

            throw new BusinessException("Permission already exists.");
        }

        Permission permission = PermissionMapper.toEntity(request);

        Permission savedPermission = permissionRepository.save(permission);

        log.info("Permission created successfully. Id: {}", savedPermission.getId());

        return PermissionMapper.toResponse(savedPermission);
    }

    @Override
    public Page<PermissionResponse> findAll(Pageable pageable) {

        log.info(
                "Fetching permissions. Page: {}, Size: {}",
                pageable.getPageNumber(),
                pageable.getPageSize()
        );

        return permissionRepository.findAll(pageable)
                .map(PermissionMapper::toResponse);
    }

    @Override
    public PermissionResponse findById(UUID id) {

        log.info("Fetching permission. Id: {}", id);

        Permission permission = getPermissionById(id);

        return PermissionMapper.toResponse(permission);
    }

    @Override
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public PermissionResponse update(UUID id, UpdatePermissionRequest request) {

        log.info("Updating permission. Id: {}", id);

        Permission permission = getPermissionById(id);

        permission.setDescription(request.getDescription());

        Permission updatedPermission = permissionRepository.save(permission);

        log.info("Permission updated successfully. Id: {}", id);

        return PermissionMapper.toResponse(updatedPermission);
    }

    @Override
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public void delete(UUID id) {

        log.info("Deleting permission. Id: {}", id);

        Permission permission = getPermissionById(id);

        permissionRepository.delete(permission);

        log.info("Permission deleted successfully. Id: {}", id);
    }

    private Permission getPermissionById(UUID id) {

        return permissionRepository.findById(id)
                .orElseThrow(() -> {

                    log.warn("Permission not found. Id: {}", id);

                    return new ResourceNotFoundException("Permission not found.");
                });
    }

}