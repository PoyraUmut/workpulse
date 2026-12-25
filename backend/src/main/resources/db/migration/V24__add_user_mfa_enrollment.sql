ALTER TABLE users
    ADD COLUMN mfa_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN mfa_secret_encrypted TEXT,
    ADD COLUMN mfa_pending_secret_encrypted TEXT;
