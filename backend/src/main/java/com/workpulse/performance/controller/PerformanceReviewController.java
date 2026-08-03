package com.workpulse.performance.controller;

import com.workpulse.common.dto.PageResponse;
import com.workpulse.performance.dto.request.CreatePerformanceReviewRequest;
import com.workpulse.performance.dto.response.PerformanceReviewResponse;
import com.workpulse.performance.service.PerformanceReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/performance-reviews")
@RequiredArgsConstructor
@Tag(name = "Performance Review", description = "Performance Review Management APIs")
public class PerformanceReviewController {

    private final PerformanceReviewService performanceReviewService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Operation(summary = "Create performance review")
    public PerformanceReviewResponse create(
            @Valid @RequestBody CreatePerformanceReviewRequest request
    ) {
        return performanceReviewService.create(request);
    }

    @GetMapping("/{reviewId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Operation(summary = "Get performance review by id")
    public PerformanceReviewResponse getById(
            @PathVariable UUID reviewId
    ) {
        return performanceReviewService.getById(reviewId);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Operation(summary = "Get all performance reviews")
    public PageResponse<PerformanceReviewResponse> getAll(
            @ParameterObject Pageable pageable
    ) {

        return PageResponse.from(
                performanceReviewService.getAll(pageable)
        );
    }

    @PostMapping("/{reviewId}/submit")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Operation(summary = "Submit performance review")
    public PerformanceReviewResponse submit(
            @PathVariable UUID reviewId
    ) {
        return performanceReviewService.submit(reviewId);
    }

    @PostMapping("/{reviewId}/complete")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','ADMIN')")
    @Operation(summary = "Complete performance review")
    public PerformanceReviewResponse complete(
            @PathVariable UUID reviewId
    ) {
        return performanceReviewService.complete(reviewId);
    }

}