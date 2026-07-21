package com.workpulse.performance.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
public class CreatePerformanceReviewRequest {

    @NotNull(message = "Employee id is required.")
    private UUID employeeId;

    @NotNull(message = "Reviewer id is required.")
    private UUID reviewerId;

    @NotNull(message = "Review period is required.")
    private LocalDate reviewPeriod;

    @NotNull(message = "Score is required.")
    @Min(value = 1, message = "Score must be at least 1.")
    @Max(value = 5, message = "Score must be at most 5.")
    private Integer score;

    @Size(max = 1000, message = "Comment must not exceed 1000 characters.")
    private String comment;

}