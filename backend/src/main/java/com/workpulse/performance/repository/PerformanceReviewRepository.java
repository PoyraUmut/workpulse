package com.workpulse.performance.repository;

import com.workpulse.performance.entity.PerformanceReview;
import org.springframework.data.jpa.repository.EntityGraph;import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface PerformanceReviewRepository extends JpaRepository<PerformanceReview, UUID> {

    boolean existsByEmployeeIdAndReviewPeriod(
            UUID employeeId,
            LocalDate reviewPeriod
    );

    @EntityGraph(attributePaths = {"employee", "reviewer"})
    Optional<PerformanceReview> findByIdAndEmployeeOrganizationId(
            UUID reviewId,
            UUID organizationId
    );

    @EntityGraph(attributePaths = {"employee", "reviewer"})
    Page<PerformanceReview> findAllByEmployeeOrganizationId(
            UUID organizationId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"employee", "reviewer"})
    Optional<PerformanceReview> findByEmployeeIdAndReviewPeriod(
            UUID employeeId,
            LocalDate reviewPeriod
    );

}