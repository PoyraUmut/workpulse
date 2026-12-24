CREATE TABLE subscription_payments (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations(id),
    billing_period VARCHAR(20) NOT NULL,
    plan_code VARCHAR(30) NOT NULL,
    amount NUMERIC(12, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    transfer_reference VARCHAR(100) NOT NULL,
    note VARCHAR(500),
    status VARCHAR(20) NOT NULL,
    verified_amount NUMERIC(12, 2),
    review_note VARCHAR(500),
    reviewed_by UUID,
    reviewed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT chk_subscription_payments_period CHECK (billing_period IN ('MONTHLY', 'YEARLY')),
    CONSTRAINT chk_subscription_payments_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT chk_subscription_payments_amount CHECK (amount > 0),
    CONSTRAINT chk_subscription_payments_verified_amount CHECK (verified_amount IS NULL OR verified_amount > 0)
);

CREATE INDEX idx_subscription_payments_org_created ON subscription_payments(organization_id, created_at DESC);
CREATE INDEX idx_subscription_payments_status_created ON subscription_payments(status, created_at ASC);

CREATE UNIQUE INDEX uq_subscription_payments_one_pending_per_org
ON subscription_payments(organization_id)
WHERE status = 'PENDING';
