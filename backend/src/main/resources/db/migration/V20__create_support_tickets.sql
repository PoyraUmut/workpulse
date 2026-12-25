CREATE TABLE support_tickets (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    subject VARCHAR(150) NOT NULL,
    category VARCHAR(30) NOT NULL,
    priority VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_by_user_id UUID NOT NULL,
    created_by_email VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT chk_support_tickets_category CHECK (category IN ('GENERAL', 'BILLING', 'ACCOUNT', 'BUG')),
    CONSTRAINT chk_support_tickets_priority CHECK (priority IN ('LOW', 'NORMAL', 'HIGH', 'URGENT')),
    CONSTRAINT chk_support_tickets_status CHECK (status IN ('OPEN', 'IN_PROGRESS', 'WAITING_FOR_CUSTOMER', 'RESOLVED', 'CLOSED'))
);

CREATE INDEX idx_support_tickets_org_updated ON support_tickets(organization_id, updated_at DESC);
CREATE INDEX idx_support_tickets_status_updated ON support_tickets(status, updated_at DESC);

CREATE TABLE support_ticket_messages (
    id UUID PRIMARY KEY,
    ticket_id UUID NOT NULL REFERENCES support_tickets(id) ON DELETE CASCADE,
    sender_user_id UUID NOT NULL,
    sender_email VARCHAR(255) NOT NULL,
    sender_role VARCHAR(30) NOT NULL,
    message VARCHAR(4000) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT chk_support_ticket_messages_sender_role CHECK (sender_role IN ('SUPER_ADMIN', 'ADMIN'))
);

CREATE INDEX idx_support_ticket_messages_ticket_created ON support_ticket_messages(ticket_id, created_at ASC);
