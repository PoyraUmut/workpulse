package com.workpulse.payroll.repository;

import com.workpulse.payroll.entity.EmployeePayrollProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EmployeePayrollProfileRepository extends JpaRepository<EmployeePayrollProfile, UUID> {
    Optional<EmployeePayrollProfile> findByEmployee_IdAndOrganization_Id(UUID employeeId, UUID organizationId);
}
