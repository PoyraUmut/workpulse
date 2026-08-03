package com.workpulse.audit.controller;

import com.workpulse.audit.dto.response.AuditLogResponse;
import com.workpulse.audit.service.AuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/audit-logs")
@RequiredArgsConstructor
@Tag(name = "Audit Log", description = "Audit Log APIs")
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    @Operation(summary = "Get all audit logs")
    public Page<AuditLogResponse> findAll(
            @ParameterObject Pageable pageable
    ) {

        return auditLogService.findAll(pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get audit log by id")
    public AuditLogResponse findById(
            @PathVariable UUID id
    ) {

        return auditLogService.findById(id);
    }

}