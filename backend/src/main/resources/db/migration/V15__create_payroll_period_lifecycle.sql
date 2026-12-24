CREATE TABLE payroll_periods (
    id uuid PRIMARY KEY,
    organization_id uuid NOT NULL REFERENCES organizations(id),
    period_year integer NOT NULL,
    period_month integer NOT NULL,
    status varchar(20) NOT NULL,
    closed_at timestamp(6),
    closed_by_user_id uuid REFERENCES users(id),
    created_at timestamp(6) NOT NULL,
    updated_at timestamp(6) NOT NULL,
    CONSTRAINT ck_payroll_period_month CHECK (period_month BETWEEN 1 AND 12),
    CONSTRAINT ck_payroll_period_status CHECK (status IN ('OPEN', 'CLOSED')),
    CONSTRAINT uk_payroll_period_organization UNIQUE (organization_id, period_year, period_month)
);

CREATE INDEX idx_payroll_period_org_status ON payroll_periods(organization_id, status);

INSERT INTO payroll_periods (
    id, organization_id, period_year, period_month, status, created_at, updated_at
)
SELECT gen_random_uuid(), e.organization_id,
       EXTRACT(YEAR FROM p.payroll_period)::integer,
       EXTRACT(MONTH FROM p.payroll_period)::integer,
       'OPEN', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM payrolls p
JOIN employees e ON e.id = p.employee_id
GROUP BY e.organization_id, EXTRACT(YEAR FROM p.payroll_period), EXTRACT(MONTH FROM p.payroll_period);
