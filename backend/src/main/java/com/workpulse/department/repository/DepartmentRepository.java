package com.workpulse.department.repository;

import com.workpulse.department.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface DepartmentRepository extends JpaRepository<Department, UUID> {

    boolean existsByNameAndOrganizationId(String name, UUID organizationId);

    boolean existsByNameAndOrganizationIdAndIdNot(
            String name,
            UUID organizationId,
            UUID id
    );

}