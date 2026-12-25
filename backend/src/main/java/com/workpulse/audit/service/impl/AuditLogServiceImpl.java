package com.workpulse.audit.service.impl;

import com.workpulse.audit.dto.response.AuditLogResponse;
import com.workpulse.audit.entity.AuditLog;
import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.mapper.AuditLogMapper;
import com.workpulse.audit.repository.AuditLogRepository;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.auth.entity.User;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantInfo;
import com.workpulse.common.security.TenantService;
import com.workpulse.organization.entity.Organization;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditLogServiceImpl implements AuditLogService {

    private final TenantService tenantService;
    private final AuditLogRepository auditLogRepository;

    @Override
    public void log(
            AuditModule module,
            AuditAction action,
            UUID entityId,
            String description
    ) {

        TenantInfo currentUser = tenantService.getCurrentUser();

        AuditLog auditLog = new AuditLog();

        auditLog.setOrganization(
                tenantService.getCurrentOrganization()
        );

        auditLog.setUserId(currentUser.userId());
        auditLog.setUserEmail(currentUser.email());

        auditLog.setModule(module);
        auditLog.setAction(action);

        auditLog.setEntityId(entityId);
        auditLog.setDescription(description);

        auditLogRepository.save(auditLog);

        log.info(
                "Audit log created. Module: {}, Action: {}",
                module,
                action
        );
    }

    @Override
    public void log(
            Organization organization,
            User user,
            AuditModule module,
            AuditAction action,
            UUID entityId,
            String description
    ) {

        AuditLog auditLog = new AuditLog();

        auditLog.setOrganization(organization);

        auditLog.setUserId(user.getId());
        auditLog.setUserEmail(user.getEmail());

        auditLog.setModule(module);
        auditLog.setAction(action);

        auditLog.setEntityId(entityId);
        auditLog.setDescription(description);

        auditLogRepository.save(auditLog);

        log.info(
                "Authentication audit log created. Module: {}, Action: {}",
                module,
                action
        );
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public Page<AuditLogResponse> findAll(Pageable pageable) {

        log.info(
                "Fetching audit logs. Page: {}, Size: {}",
                pageable.getPageNumber(),
                pageable.getPageSize()
        );

        return auditLogRepository
                .findAllByOrganizationId(
                        tenantService.getOrganizationId(),
                        pageable
                )
                .map(AuditLogMapper::toResponse);
    }

    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public AuditLogResponse findById(UUID id) {

        log.info("Fetching audit log. Id: {}", id);

        AuditLog auditLog = auditLogRepository
                .findByIdAndOrganizationId(
                        id,
                        tenantService.getOrganizationId()
                )
                .orElseThrow(() -> {

                    log.warn("Audit log not found. Id: {}", id);

                    return new ResourceNotFoundException(
                            "Audit log not found."
                    );
                });

        return AuditLogMapper.toResponse(auditLog);
    }

}