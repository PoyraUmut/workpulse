package com.workpulse.branch.repository;

import com.workpulse.branch.entity.Branch;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface BranchRepository extends JpaRepository<Branch, UUID> {

    Page<Branch> findAllByOrganizationId(UUID organizationId, Pageable pageable);

    Optional<Branch> findByIdAndOrganizationId(UUID id, UUID organizationId);

    boolean existsByNameAndOrganizationId(String name, UUID organizationId);

    boolean existsByNameAndOrganizationIdAndIdNot(String name, UUID organizationId, UUID id);

    boolean existsByIdAndOrganizationIdAndStatus(UUID id, UUID organizationId, com.workpulse.branch.enums.BranchStatus status);

    long countByOrganizationIdAndStatus(UUID organizationId, com.workpulse.branch.enums.BranchStatus status);
}
