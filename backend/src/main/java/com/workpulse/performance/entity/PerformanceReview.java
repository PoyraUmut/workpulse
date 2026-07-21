package com.workpulse.performance.entity;

import com.workpulse.common.entity.AuditableEntity;
import com.workpulse.employee.entity.Employee;
import com.workpulse.performance.enums.PerformanceReviewStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(
        name = "performance_reviews",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_performance_employee_period",
                        columnNames = {"employee_id", "review_period"}
                )
        },
        indexes = {
                @Index(name = "idx_performance_employee", columnList = "employee_id"),
                @Index(name = "idx_performance_reviewer", columnList = "reviewer_id"),
                @Index(name = "idx_performance_period", columnList = "review_period"),
                @Index(name = "idx_performance_status", columnList = "status")
        }
)
public class PerformanceReview extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reviewer_id", nullable = false)
    private Employee reviewer;

    @Column(name = "review_period", nullable = false)
    private LocalDate reviewPeriod;

    @Column(nullable = false)
    private Integer score;

    @Column(length = 1000)
    private String comment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PerformanceReviewStatus status;

    @Column(name = "review_date")
    private LocalDate reviewDate;

}