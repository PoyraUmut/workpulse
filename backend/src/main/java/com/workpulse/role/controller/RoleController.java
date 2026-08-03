package com.workpulse.role.controller;

import com.workpulse.common.dto.PageResponse;
import com.workpulse.role.dto.request.CreateRoleRequest;
import com.workpulse.role.dto.request.UpdateRoleRequest;
import com.workpulse.role.dto.response.RoleResponse;
import com.workpulse.role.service.RoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;

    @PostMapping
    public RoleResponse create(
            @Valid @RequestBody CreateRoleRequest request
    ) {
        return roleService.create(request);
    }

    @GetMapping
    public PageResponse<RoleResponse> findAll(
            @ParameterObject Pageable pageable
    ) {

        return PageResponse.from(
                roleService.findAll(pageable)
        );
    }

    @GetMapping("/{id}")
    public RoleResponse findById(
            @PathVariable UUID id
    ) {
        return roleService.findById(id);
    }

    @PutMapping("/{id}")
    public RoleResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRoleRequest request
    ) {
        return roleService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public void delete(
            @PathVariable UUID id
    ) {
        roleService.delete(id);
    }

}