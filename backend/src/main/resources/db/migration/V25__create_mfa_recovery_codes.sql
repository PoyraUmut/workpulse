CREATE TABLE mfa_recovery_codes (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    code_hash VARCHAR(64) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    used_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT uk_mfa_recovery_codes_user_hash UNIQUE (user_id, code_hash)
);

CREATE INDEX idx_mfa_recovery_codes_user_unused
    ON mfa_recovery_codes(user_id)
    WHERE used_at IS NULL;
