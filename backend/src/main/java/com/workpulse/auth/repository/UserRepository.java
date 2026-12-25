package com.workpulse.auth.repository;

import com.workpulse.auth.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    @EntityGraph(attributePaths = {
            "assignedRole",
            "assignedRole.permissions",
            "organization"
    })
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<User> findByEmployee_Id(UUID employeeId);

    Optional<User> findByEmployee_IdAndOrganization_Id(UUID employeeId, UUID organizationId);

    @EntityGraph(attributePaths = {"employee", "assignedRole"})
    Page<User> findAllByOrganization_Id(java.util.UUID organizationId, Pageable pageable);

    @EntityGraph(attributePaths = "employee")
    Optional<User> findByIdAndOrganization_Id(
            UUID id,
            UUID organizationId
    );

}