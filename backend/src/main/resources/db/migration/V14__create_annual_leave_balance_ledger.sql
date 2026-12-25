CREATE TABLE leave_balance_entries (
    id uuid PRIMARY KEY,
    organization_id uuid NOT NULL REFERENCES organizations(id),
    employee_id uuid NOT NULL REFERENCES employees(id),
    leave_year integer NOT NULL,
    entry_type varchar(20) NOT NULL,
    days_delta integer NOT NULL,
    leave_request_id uuid REFERENCES leave_requests(id),
    description varchar(255),
    created_at timestamp(6) NOT NULL,
    updated_at timestamp(6) NOT NULL,
    CONSTRAINT ck_leave_balance_entry_type CHECK (entry_type IN ('ALLOCATION', 'CARRY_OVER', 'USAGE', 'REVERSAL', 'ADJUSTMENT')),
    CONSTRAINT ck_leave_balance_days_non_zero CHECK (days_delta <> 0),
    CONSTRAINT uk_leave_balance_leave_type UNIQUE (leave_request_id, entry_type, leave_year)
);

CREATE INDEX idx_leave_balance_employee_year ON leave_balance_entries(employee_id, leave_year);
CREATE INDEX idx_leave_balance_organization ON leave_balance_entries(organization_id);

INSERT INTO leave_balance_entries (
    id, organization_id, employee_id, leave_year, entry_type, days_delta,
    description, created_at, updated_at
)
SELECT gen_random_uuid(), e.organization_id, e.id, EXTRACT(YEAR FROM CURRENT_DATE)::integer,
       'ALLOCATION', s.annual_leave_days,
       'Initial annual entitlement from organization settings.',
       CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM employees e
JOIN organization_settings s ON s.organization_id = e.organization_id
WHERE s.annual_leave_days > 0;

INSERT INTO leave_balance_entries (
    id, organization_id, employee_id, leave_year, entry_type, days_delta,
    leave_request_id, description, created_at, updated_at
)
SELECT gen_random_uuid(), e.organization_id, e.id, EXTRACT(YEAR FROM l.start_date)::integer,
       'USAGE', -l.total_days, l.id,
       'Backfilled approved annual leave.',
       CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM leave_requests l
JOIN employees e ON e.id = l.employee_id
WHERE l.leave_type = 'ANNUAL'
  AND l.status = 'APPROVED'
  AND EXTRACT(YEAR FROM l.start_date) = EXTRACT(YEAR FROM CURRENT_DATE);
