package com.workpulse.dashboard.dto;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;

import java.time.LocalDateTime;

public record DashboardActivityResponse(

        AuditModule module,

        AuditAction action,

        LocalDateTime createdAt

) {
}
