package com.workpulse.permission.controller;

import com.workpulse.common.dto.PageResponse;
import com.workpulse.permission.dto.request.CreatePermissionRequest;
import com.workpulse.permission.dto.request.UpdatePermissionRequest;
import com.workpulse.permission.dto.response.PermissionResponse;
import com.workpulse.permission.service.PermissionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/permissions")
@RequiredArgsConstructor
public class PermissionController {

    private final PermissionService permissionService;

    @PostMapping
    public PermissionResponse create(
            @Valid @RequestBody CreatePermissionRequest request
    ) {
        return permissionService.create(request);
    }

    @GetMapping
    public PageResponse<PermissionResponse> findAll(
            @ParameterObject Pageable pageable
    ) {

        return PageResponse.from(
                permissionService.findAll(pageable)
        );
    }

    @GetMapping("/{id}")
    public PermissionResponse findById(
            @PathVariable UUID id
    ) {
        return permissionService.findById(id);
    }

    @PutMapping("/{id}")
    public PermissionResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdatePermissionRequest request
    ) {
        return permissionService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public void delete(
            @PathVariable UUID id
    ) {
        permissionService.delete(id);
    }

}