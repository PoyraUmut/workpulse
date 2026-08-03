package com.workpulse.organizationSettings.repository;

import com.workpulse.organizationSettings.entity.OrganizationSettings;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OrganizationSettingsRepository extends JpaRepository<OrganizationSettings, UUID> {

    @EntityGraph(attributePaths = "organization")
    Optional<OrganizationSettings> findByOrganizationId(UUID organizationId);

    boolean existsByOrganizationId(UUID organizationId);

}