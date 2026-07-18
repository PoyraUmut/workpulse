package com.workpulse.department.repository;

import com.workpulse.department.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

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

}