package com.workpulse.report.controller;

import com.workpulse.common.security.TenantContext;
import com.workpulse.common.security.TenantInfo;
import com.workpulse.report.service.OrganizationDataExportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.time.LocalDate;
import java.time.ZoneOffset;

@RestController
@RequestMapping("/api/v1/exports")
@RequiredArgsConstructor
public class OrganizationDataExportController {

    private final OrganizationDataExportService organizationDataExportService;

    @GetMapping("/organization")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<StreamingResponseBody> exportOrganization() {
        TenantInfo tenantInfo = TenantContext.getCurrentUser();
        if (tenantInfo == null) {
            throw new IllegalStateException("Authenticated tenant context is required for organization export.");
        }

        StreamingResponseBody responseBody = outputStream -> {
            TenantContext.setCurrentUser(tenantInfo);
            try {
                organizationDataExportService.writeExport(outputStream);
            } finally {
                TenantContext.clear();
            }
        };

        String fileName = "workpulse-export-" + LocalDate.now(ZoneOffset.UTC) + ".zip";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/zip"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .body(responseBody);
    }
}
