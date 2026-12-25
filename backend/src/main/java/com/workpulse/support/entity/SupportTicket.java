package com.workpulse.support.entity;

import com.workpulse.common.entity.AuditableEntity;
import com.workpulse.organization.entity.Organization;
import com.workpulse.support.enums.SupportTicketCategory;
import com.workpulse.support.enums.SupportTicketPriority;
import com.workpulse.support.enums.SupportTicketStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(
        name = "support_tickets",
        indexes = {
                @Index(name = "idx_support_tickets_org_updated", columnList = "organization_id, updated_at"),
                @Index(name = "idx_support_tickets_status_updated", columnList = "status, updated_at")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class SupportTicket extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;

    @Column(nullable = false, length = 150)
    private String subject;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SupportTicketCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SupportTicketPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private SupportTicketStatus status;

    @Column(name = "created_by_user_id", nullable = false)
    private UUID createdByUserId;

    @Column(name = "created_by_email", nullable = false, length = 255)
    private String createdByEmail;
}
