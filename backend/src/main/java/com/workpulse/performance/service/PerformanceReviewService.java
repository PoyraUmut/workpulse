package com.workpulse.performance.service;

import com.workpulse.performance.dto.request.CreatePerformanceReviewRequest;
import com.workpulse.performance.dto.response.PerformanceReviewResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface PerformanceReviewService {

    PerformanceReviewResponse create(CreatePerformanceReviewRequest request);

    PerformanceReviewResponse getById(UUID reviewId);

    Page<PerformanceReviewResponse> getAll(Pageable pageable);

    PerformanceReviewResponse submit(UUID reviewId);

    PerformanceReviewResponse complete(UUID reviewId);

}