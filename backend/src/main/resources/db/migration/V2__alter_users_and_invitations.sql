-- V2: Add Employee <-> User link, invitation tokens, is_owner flag

-- 1. Add is_owner to employees
ALTER TABLE employees ADD COLUMN is_owner boolean NOT NULL DEFAULT false;

-- 2. Add employee_id FK on users (nullable: only the owner is created without an
--    pre-existing employee; in all normal flows users.employee_id is set)
ALTER TABLE users ADD COLUMN employee_id uuid;
ALTER TABLE users ADD CONSTRAINT fk_users_employee FOREIGN KEY (employee_id) REFERENCES employees(id);

-- 3. Invitation tokens table for the employee invitation flow
CREATE TABLE invitation_tokens (
    id          uuid PRIMARY KEY,
    organization_id uuid NOT NULL,
    employee_id     uuid NOT NULL,
    token           varchar(255) NOT NULL,
    expires_at      timestamp(6) without time zone NOT NULL,
    used            boolean NOT NULL DEFAULT false,
    created_at      timestamp(6) without time zone NOT NULL,
    updated_at      timestamp(6) without time zone NOT NULL,
    CONSTRAINT fk_invitation_employee  FOREIGN KEY (employee_id) REFERENCES employees(id),
    CONSTRAINT fk_invitation_organization FOREIGN KEY (organization_id) REFERENCES organizations(id)
);

CREATE UNIQUE INDEX uk_invitation_token ON invitation_tokens (token);
CREATE INDEX idx_invitation_organization ON invitation_tokens (organization_id);
CREATE INDEX idx_invitation_expires ON invitation_tokens (expires_at);
