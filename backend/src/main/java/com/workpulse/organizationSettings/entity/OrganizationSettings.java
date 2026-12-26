package com.workpulse.organizationSettings.entity;

import com.workpulse.common.entity.AuditableEntity;
import com.workpulse.organization.entity.Organization;
import com.workpulse.organizationSettings.converter.WorkingDaysConverter;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

@Entity
@Table(name = "organization_settings")
@Getter
@Setter
@NoArgsConstructor
public class OrganizationSettings extends AuditableEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id", nullable = false, unique = true)
    private Organization organization;

    @Column(nullable = false)
    private LocalTime workingHoursStart;

    @Column(nullable = false)
    private LocalTime workingHoursEnd;

    @Convert(converter = WorkingDaysConverter.class)
    @Column(name = "working_days", nullable = false, length = 50)
    private List<DayOfWeek> workingDays = List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);

    @Column(nullable = false)
    private Integer annualLeaveDays;

    @Column(nullable = false)
    private Integer probationPeriodMonths;

    @Column(nullable = false)
    private Integer payrollDay;

    @Column(nullable = false)
    private Boolean carryOverLeave;

    @Column(nullable = false)
    private Integer maxCarryOverDays;

    @Column(nullable = false)
    private Boolean automaticPayroll;

    @Column(nullable = false, length = 10)
    private String companyLanguage;
}
