package com.workpulse.organization.controller;

import com.workpulse.organization.dto.request.CreateOrganizationRequest;
import com.workpulse.organization.dto.request.UpdateOrganizationRequest;
import com.workpulse.organization.dto.response.OrganizationResponse;
import com.workpulse.organization.service.OrganizationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations")
@RequiredArgsConstructor
@Tag(
        name = "Organization",
        description = "Organization management endpoints"
)
public class OrganizationController {

    private final OrganizationService organizationService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new organization")
    public OrganizationResponse create(
            @Valid @RequestBody CreateOrganizationRequest request
    ) {
        return organizationService.create(request);
    }

    @GetMapping
    @Operation(summary = "Get all organizations")
    public List<OrganizationResponse> findAll() {
        return organizationService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get organization by id")
    public OrganizationResponse findById(@PathVariable UUID id) {
        return organizationService.findById(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update organization")
    public OrganizationResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateOrganizationRequest request
    ) {
        return organizationService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete organization")
    public void delete(@PathVariable UUID id) {
        organizationService.delete(id);
    }
}