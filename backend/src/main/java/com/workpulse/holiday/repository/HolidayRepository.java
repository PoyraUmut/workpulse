package com.workpulse.holiday.repository;

import com.workpulse.holiday.entity.Holiday;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface HolidayRepository extends JpaRepository<Holiday, UUID> {

    boolean existsByNameAndDateAndOrganizationId(
            String name,
            LocalDate date,
            UUID organizationId
    );

    boolean existsByNameAndDateAndOrganizationIdAndIdNot(
            String name,
            LocalDate date,
            UUID organizationId,
            UUID id
    );

    Optional<Holiday> findByIdAndOrganizationId(
            UUID id,
            UUID organizationId
    );

    java.util.List<Holiday> findAllByOrganizationIdAndDateBetween(UUID organizationId, LocalDate startDate, LocalDate endDate);

    java.util.List<Holiday> findAllByOrganizationIdAndRecurringTrue(UUID organizationId);

    Page<Holiday> findAllByOrganizationId(
            UUID organizationId,
            Pageable pageable
    );

}