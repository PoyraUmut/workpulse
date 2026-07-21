package com.workpulse.performance.dto.response;

import com.workpulse.performance.enums.PerformanceReviewStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
public class PerformanceReviewResponse {

    private UUID id;

    private UUID employeeId;

    private String employeeName;

    private UUID reviewerId;

    private String reviewerName;

    private LocalDate reviewPeriod;

    private Integer score;

    private String comment;

    private PerformanceReviewStatus status;

    private LocalDate reviewDate;

}