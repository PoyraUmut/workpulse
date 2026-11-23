package com.workpulse.audit.repository;

import com.workpulse.audit.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    Page<AuditLog> findAllByOrganizationId(
            UUID organizationId,
            Pageable pageable
    );

    Optional<AuditLog> findByIdAndOrganizationId(
            UUID id,
            UUID organizationId
    );

    List<AuditLog> findTop5ByOrganizationIdOrderByCreatedAtDesc(
            UUID organizationId
    );

}
