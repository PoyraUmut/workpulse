package com.workpulse.employee.entity;

import com.workpulse.common.entity.AuditableEntity;
import com.workpulse.employee.entity.Employee;
import com.workpulse.organization.entity.Organization;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "employee_employment_periods", uniqueConstraints = {
        @UniqueConstraint(name = "uk_employee_employment_period_start", columnNames = {"employee_id", "start_date"})
})
@Getter
@Setter
@NoArgsConstructor
public class EmployeeEmploymentPeriod extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "termination_reason", length = 500)
    private String terminationReason;

    @Column(name = "end_date_estimated", nullable = false)
    private Boolean endDateEstimated = false;

    @Column(name = "is_current", nullable = false)
    private Boolean current = false;
}
