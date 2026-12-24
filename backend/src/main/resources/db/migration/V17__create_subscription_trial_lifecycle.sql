CREATE TABLE subscriptions (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL UNIQUE REFERENCES organizations(id),
    plan_code VARCHAR(30) NOT NULL,
    status VARCHAR(30) NOT NULL,
    trial_started_at TIMESTAMP NOT NULL,
    trial_ends_at TIMESTAMP NOT NULL,
    current_period_start TIMESTAMP NOT NULL,
    current_period_end TIMESTAMP NOT NULL,
    cancel_at_period_end BOOLEAN NOT NULL DEFAULT FALSE,
    cancelled_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT chk_subscriptions_status CHECK (status IN ('TRIALING', 'ACTIVE', 'PAST_DUE', 'EXPIRED', 'CANCELLED')),
    CONSTRAINT chk_subscriptions_trial_dates CHECK (trial_ends_at > trial_started_at),
    CONSTRAINT chk_subscriptions_period_dates CHECK (current_period_end > current_period_start)
);

CREATE INDEX idx_subscriptions_status_period_end ON subscriptions(status, current_period_end);

INSERT INTO subscriptions (
    id,
    organization_id,
    plan_code,
    status,
    trial_started_at,
    trial_ends_at,
    current_period_start,
    current_period_end,
    cancel_at_period_end,
    created_at,
    updated_at
)
SELECT
    gen_random_uuid(),
    id,
    'TRIAL',
    'TRIALING',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP + INTERVAL '30 days',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP + INTERVAL '30 days',
    FALSE,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM organizations;
