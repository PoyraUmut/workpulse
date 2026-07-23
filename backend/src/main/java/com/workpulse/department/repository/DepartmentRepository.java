package com.workpulse.department.repository;

import com.workpulse.department.entity.Department;
import com.workpulse.department.enums.DepartmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface DepartmentRepository extends JpaRepository<Department, UUID> {

    boolean existsByNameAndOrganizationId(String name, UUID organizationId);

    boolean existsByNameAndOrganizationIdAndIdNot(
            String name,
            UUID organizationId,
            UUID id
    );

    Optional<Department> findByIdAndOrganizationId(
            UUID id,
            UUID organizationId
    );

    Page<Department> findAllByOrganizationId(
            UUID organizationId,
            Pageable pageable
    );

    long countByOrganizationId(UUID organizationId);

    long countByOrganizationIdAndStatus(
            UUID organizationId,
            DepartmentStatus status
    );
}