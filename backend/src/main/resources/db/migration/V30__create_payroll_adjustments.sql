ALTER TABLE payrolls
    ADD COLUMN adjustment_earnings numeric(12, 2) NOT NULL DEFAULT 0.00,
    ADD COLUMN adjustment_deductions numeric(12, 2) NOT NULL DEFAULT 0.00;

CREATE TABLE payroll_adjustments (
    id uuid PRIMARY KEY,
    original_payroll_id uuid NOT NULL REFERENCES payrolls(id),
    employee_id uuid NOT NULL REFERENCES employees(id),
    organization_id uuid NOT NULL REFERENCES organizations(id),
    adjustment_period date NOT NULL,
    type varchar(20) NOT NULL CHECK (type IN ('EARNING', 'DEDUCTION')),
    amount numeric(12, 2) NOT NULL CHECK (amount > 0),
    reason varchar(500) NOT NULL,
    status varchar(20) NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    created_by_user_id uuid REFERENCES users(id),
    decided_by_user_id uuid REFERENCES users(id),
    decided_at timestamp(6),
    applied_payroll_id uuid REFERENCES payrolls(id),
    created_at timestamp(6) NOT NULL,
    updated_at timestamp(6) NOT NULL
);

CREATE INDEX idx_payroll_adjustment_target
    ON payroll_adjustments (employee_id, adjustment_period, status);
