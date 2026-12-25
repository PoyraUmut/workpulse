package com.workpulse.security;

import com.workpulse.audit.service.impl.AuditLogServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrganizationAuditAccessTest {

    @Test
    void auditLogReadsShouldRequireAdministratorRole() throws Exception {
        PreAuthorize listAuthorization = AuditLogServiceImpl.class
                .getMethod("findAll", Pageable.class)
                .getAnnotation(PreAuthorize.class);
        PreAuthorize detailAuthorization = AuditLogServiceImpl.class
                .getMethod("findById", UUID.class)
                .getAnnotation(PreAuthorize.class);

        assertEquals("hasRole('ADMIN')", listAuthorization.value());
        assertEquals("hasRole('ADMIN')", detailAuthorization.value());
    }
}
