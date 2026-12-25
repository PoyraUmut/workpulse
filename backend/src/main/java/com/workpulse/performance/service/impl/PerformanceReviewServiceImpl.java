package com.workpulse.performance.service.impl;

import com.workpulse.audit.enums.AuditAction;
import com.workpulse.audit.enums.AuditModule;
import com.workpulse.audit.service.AuditLogService;
import com.workpulse.common.exception.BusinessException;
import com.workpulse.common.exception.ResourceNotFoundException;
import com.workpulse.common.security.TenantService;
import com.workpulse.employee.entity.Employee;
import com.workpulse.employee.repository.EmployeeRepository;
import com.workpulse.performance.dto.request.CreatePerformanceReviewRequest;
import com.workpulse.performance.dto.response.PerformanceReviewResponse;
import com.workpulse.performance.entity.PerformanceReview;
import com.workpulse.performance.enums.PerformanceReviewStatus;
import com.workpulse.performance.mapper.PerformanceReviewMapper;
import com.workpulse.performance.repository.PerformanceReviewRepository;
import com.workpulse.performance.service.PerformanceReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PerformanceReviewServiceImpl implements PerformanceReviewService {

    private final PerformanceReviewRepository performanceReviewRepository;
    private final EmployeeRepository employeeRepository;
    private final TenantService tenantService;
    private final AuditLogService auditLogService;

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public PerformanceReviewResponse create(CreatePerformanceReviewRequest request) {

        UUID organizationId = tenantService.getOrganizationId();

        Employee employee = employeeRepository
                .findByIdAndOrganizationId(
                        request.getEmployeeId(),
                        organizationId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException("Employee not found."));

        Employee reviewer = employeeRepository
                .findByIdAndOrganizationId(
                        request.getReviewerId(),
                        organizationId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException("Reviewer not found."));

        if (request.getEmployeeId().equals(request.getReviewerId())) {
            throw new BusinessException(
                    "Employee and reviewer cannot be the same person."
            );
        }

        if (performanceReviewRepository.existsByEmployeeIdAndReviewPeriod(
                request.getEmployeeId(),
                request.getReviewPeriod()
        )) {
            throw new BusinessException(
                    "Performance review already exists for this employee and period."
            );
        }

        PerformanceReview review = PerformanceReviewMapper.toEntity(
                request,
                employee,
                reviewer
        );

        PerformanceReview savedReview =
                performanceReviewRepository.save(review);

        auditLogService.log(
                AuditModule.PERFORMANCE_REVIEW,
                AuditAction.CREATE,
                savedReview.getId(),
                "Performance review created for employee: "
                        + employee.getEmail()
        );

        return PerformanceReviewMapper.toResponse(savedReview);
    }

    private PerformanceReview getReview(UUID reviewId) {

        UUID organizationId = tenantService.getOrganizationId();

        return performanceReviewRepository
                .findByIdAndEmployeeOrganizationId(
                        reviewId,
                        organizationId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Performance review not found."
                        ));
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public PerformanceReviewResponse getById(UUID reviewId) {

        return PerformanceReviewMapper.toResponse(
                getReview(reviewId)
        );
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public Page<PerformanceReviewResponse> getAll(Pageable pageable) {

        UUID organizationId = tenantService.getOrganizationId();

        return performanceReviewRepository
                .findAllByEmployeeOrganizationId(
                        organizationId,
                        pageable
                )
                .map(PerformanceReviewMapper::toResponse);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public PerformanceReviewResponse submit(UUID reviewId) {

        PerformanceReview review = getReview(reviewId);

        if (review.getStatus() != PerformanceReviewStatus.DRAFT) {
            throw new BusinessException(
                    "Only draft performance reviews can be submitted."
            );
        }

        review.setStatus(PerformanceReviewStatus.SUBMITTED);

        PerformanceReview updatedReview =
                performanceReviewRepository.save(review);

        auditLogService.log(
                AuditModule.PERFORMANCE_REVIEW,
                AuditAction.SUBMIT,
                updatedReview.getId(),
                "Performance review submitted."
        );

        return PerformanceReviewMapper.toResponse(updatedReview);
    }

    @Override
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'ADMIN')")
    public PerformanceReviewResponse complete(UUID reviewId) {

        PerformanceReview review = getReview(reviewId);

        if (review.getStatus() != PerformanceReviewStatus.SUBMITTED) {
            throw new BusinessException(
                    "Only submitted performance reviews can be completed."
            );
        }

        review.setStatus(PerformanceReviewStatus.COMPLETED);
        review.setReviewDate(LocalDate.now());

        PerformanceReview updatedReview =
                performanceReviewRepository.save(review);

        auditLogService.log(
                AuditModule.PERFORMANCE_REVIEW,
                AuditAction.COMPLETE,
                updatedReview.getId(),
                "Performance review completed."
        );

        return PerformanceReviewMapper.toResponse(updatedReview);
    }

}