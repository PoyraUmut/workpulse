package com.workpulse.holiday.entity;

import com.workpulse.common.entity.AuditableEntity;
import com.workpulse.organization.entity.Organization;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(
        name = "holidays",
        uniqueConstraints = {
                @UniqueConstraint(
                        columnNames = {
                                "organization_id",
                                "holiday_date",
                                "name"
                        }
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Holiday extends AuditableEntity {

    @NotBlank
    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "holiday_date", nullable = false)
    private LocalDate date;

    @Column(length = 255)
    private String description;

    @Column(nullable = false)
    private Boolean recurring = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

}