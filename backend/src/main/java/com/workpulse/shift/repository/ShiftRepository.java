package com.workpulse.shift.repository;

import com.workpulse.shift.entity.Shift;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ShiftRepository extends JpaRepository<Shift, UUID> {

    Optional<Shift> findByIdAndOrganization_Id(UUID id, UUID organizationId);

    Page<Shift> findAllByOrganization_Id(UUID organizationId, Pageable pageable);

    boolean existsByNameIgnoreCaseAndOrganization_Id(String name, UUID organizationId);


    boolean existsByNameIgnoreCaseAndOrganization_IdAndIdNot(
            String name,
            UUID organizationId,
            UUID id
    );
}