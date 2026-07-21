package com.workpulse.performance.mapper;

import com.workpulse.employee.entity.Employee;
import com.workpulse.performance.dto.request.CreatePerformanceReviewRequest;
import com.workpulse.performance.dto.response.PerformanceReviewResponse;
import com.workpulse.performance.entity.PerformanceReview;
import com.workpulse.performance.enums.PerformanceReviewStatus;

public class PerformanceReviewMapper {

    public static PerformanceReview toEntity(
            CreatePerformanceReviewRequest request,
            Employee employee,
            Employee reviewer
    ) {
        PerformanceReview review = new PerformanceReview();

        review.setEmployee(employee);
        review.setReviewer(reviewer);
        review.setReviewPeriod(request.getReviewPeriod());
        review.setScore(request.getScore());
        review.setComment(request.getComment());
        review.setStatus(PerformanceReviewStatus.DRAFT);

        return review;
    }

    public static PerformanceReviewResponse toResponse(PerformanceReview review) {
        PerformanceReviewResponse response = new PerformanceReviewResponse();

        response.setId(review.getId());

        response.setEmployeeId(review.getEmployee().getId());
        response.setEmployeeName(review.getEmployee().getFullName());

        response.setReviewerId(review.getReviewer().getId());
        response.setReviewerName(review.getReviewer().getFullName());

        response.setReviewPeriod(review.getReviewPeriod());
        response.setScore(review.getScore());
        response.setComment(review.getComment());
        response.setStatus(review.getStatus());
        response.setReviewDate(review.getReviewDate());

        return response;
    }

}