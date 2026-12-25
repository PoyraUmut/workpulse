CREATE TABLE employee_employment_periods (
    id uuid PRIMARY KEY,
    employee_id uuid NOT NULL,
    organization_id uuid NOT NULL,
    start_date date NOT NULL,
    end_date date,
    termination_reason varchar(500),
    end_date_estimated boolean NOT NULL DEFAULT false,
    is_current boolean NOT NULL DEFAULT false,
    created_at timestamp(6) NOT NULL,
    updated_at timestamp(6) NOT NULL,
    CONSTRAINT fk_employee_employment_period_employee_org
        FOREIGN KEY (employee_id, organization_id)
        REFERENCES employees (id, organization_id),
    CONSTRAINT ck_employee_employment_period_dates
        CHECK (end_date IS NULL OR end_date >= start_date),
    CONSTRAINT ck_employee_employment_period_current
        CHECK (NOT is_current OR end_date IS NULL),
    CONSTRAINT uk_employee_employment_period_start
        UNIQUE (employee_id, start_date)
);

CREATE UNIQUE INDEX uk_employee_employment_period_current
    ON employee_employment_periods (employee_id)
    WHERE is_current = true;

CREATE INDEX idx_employee_employment_period_org_employee_start
    ON employee_employment_periods (organization_id, employee_id, start_date DESC);

INSERT INTO employee_employment_periods (
    id,
    employee_id,
    organization_id,
    start_date,
    end_date,
    termination_reason,
    end_date_estimated,
    is_current,
    created_at,
    updated_at
)
SELECT
    gen_random_uuid(),
    employee.id,
    employee.organization_id,
    employee.hire_date,
    NULL,
    CASE
        WHEN employee.status = 'INACTIVE'
            THEN 'Legacy inactive employee; exact termination date was not recorded.'
        ELSE NULL
    END,
    employee.status = 'INACTIVE',
    employee.status <> 'INACTIVE',
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM employees employee;
