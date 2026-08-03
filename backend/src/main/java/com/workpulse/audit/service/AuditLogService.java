package com.workpulse.audit.service;

import com.workpulse.audit.dto.response.AuditLogResponse;
import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.auth.entity.User;
import com.workpulse.organization.entity.Organization;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface AuditLogService {

    void log(
            AuditModule module,
            AuditAction action,
            UUID entityId,
            String description
    );

    void log(
            Organization organization,
            User user,
            AuditModule module,
            AuditAction action,
            UUID entityId,
            String description
    );



    Page<AuditLogResponse> findAll(Pageable pageable);

    AuditLogResponse findById(UUID id);

}