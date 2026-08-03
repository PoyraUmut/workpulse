package com.workpulse.audit.dto.response;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;

import java.time.LocalDateTime;
import java.util.UUID;

public record AuditLogResponse(

        UUID id,

        UUID userId,

        String userEmail,

        AuditModule module,

        AuditAction action,

        UUID entityId,

        String description,

        String ipAddress,

        LocalDateTime createdAt

) {
}