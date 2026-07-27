package com.workpulse.role.repository;

import com.workpulse.role.entity.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {

    @EntityGraph(attributePaths = "permissions")
    Page<Role> findAllByOrganizationId(
            UUID organizationId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "permissions")
    Optional<Role> findByIdAndOrganizationId(
            UUID id,
            UUID organizationId
    );

    Optional<Role> findByOrganizationIdAndName(
            UUID organizationId,
            String name
    );

    boolean existsByOrganizationIdAndName(
            UUID organizationId,
            String name
    );

}