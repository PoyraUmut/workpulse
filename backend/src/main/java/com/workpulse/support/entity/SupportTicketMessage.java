package com.workpulse.support.entity;

import com.workpulse.auth.enums.UserRole;
import com.workpulse.common.entity.AuditableEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(
        name = "support_ticket_messages",
        indexes = {
                @Index(name = "idx_support_ticket_messages_ticket_created", columnList = "ticket_id, created_at")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class SupportTicketMessage extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false)
    private SupportTicket ticket;

    @Column(name = "sender_user_id", nullable = false)
    private UUID senderUserId;

    @Column(name = "sender_email", nullable = false, length = 255)
    private String senderEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "sender_role", nullable = false, length = 30)
    private UserRole senderRole;

    @Column(nullable = false, length = 4000)
    private String message;
}
