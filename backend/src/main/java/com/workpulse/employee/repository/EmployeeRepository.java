package com.workpulse.employee.repository;

import com.workpulse.employee.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

public interface EmployeeRepository extends JpaRepository<Employee, UUID> {

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, UUID id);


    Optional<Employee> findByIdAndOrganizationId(
            UUID id,
            UUID organizationId
    );

    Page<Employee> findAllByOrganizationId(
            UUID organizationId,
            Pageable pageable
    );
}