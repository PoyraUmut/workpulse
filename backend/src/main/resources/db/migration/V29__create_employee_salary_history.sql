CREATE TABLE employee_salary_history (
    id uuid PRIMARY KEY,
    employee_id uuid NOT NULL REFERENCES employees(id),
    organization_id uuid NOT NULL REFERENCES organizations(id),
    effective_from date NOT NULL,
    salary numeric(12, 2) NOT NULL CHECK (salary >= 0),
    reason varchar(500) NOT NULL,
    created_by_user_id uuid REFERENCES users(id),
    created_at timestamp(6) NOT NULL,
    updated_at timestamp(6) NOT NULL,
    CONSTRAINT uk_employee_salary_effective_date UNIQUE (employee_id, effective_from)
);

CREATE INDEX idx_employee_salary_history_org_employee_date
    ON employee_salary_history (organization_id, employee_id, effective_from DESC);

INSERT INTO employee_salary_history (
    id, employee_id, organization_id, effective_from, salary, reason, created_at, updated_at
)
SELECT gen_random_uuid(), id, organization_id, hire_date, salary,
       'Initial salary from employee profile', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM employees
ON CONFLICT (employee_id, effective_from) DO NOTHING;
