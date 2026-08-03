package com.workpulse.organizationSettings.controller;

import com.workpulse.organizationSettings.dto.request.UpdateOrganizationSettingsRequest;
import com.workpulse.organizationSettings.dto.response.OrganizationSettingsResponse;
import com.workpulse.organizationSettings.service.OrganizationSettingsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/organization-settings")
@RequiredArgsConstructor
@Tag(name = "Organization Settings", description = "Organization settings management APIs")
public class OrganizationSettingsController {

    private final OrganizationSettingsService organizationSettingsService;

    @GetMapping
    @Operation(summary = "Get organization settings")
    public OrganizationSettingsResponse getSettings() {

        return organizationSettingsService.getSettings();
    }

    @PutMapping
    @Operation(summary = "Update organization settings")
    public OrganizationSettingsResponse update(
            @Valid @RequestBody UpdateOrganizationSettingsRequest request
    ) {

        return organizationSettingsService.update(request);
    }

}