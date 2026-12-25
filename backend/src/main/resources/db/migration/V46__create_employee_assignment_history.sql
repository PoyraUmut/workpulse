CREATE TABLE employee_assignment_history (
    id uuid PRIMARY KEY,
    employee_id uuid NOT NULL,
    organization_id uuid NOT NULL,
    branch_id uuid NOT NULL,
    department_id uuid NOT NULL,
    manager_id uuid,
    effective_from date NOT NULL,
    effective_to date,
    is_current boolean NOT NULL DEFAULT false,
    legacy_snapshot boolean NOT NULL DEFAULT false,
    created_at timestamp(6) NOT NULL,
    updated_at timestamp(6) NOT NULL,
    CONSTRAINT fk_employee_assignment_history_employee_org
        FOREIGN KEY (employee_id, organization_id)
        REFERENCES employees (id, organization_id),
    CONSTRAINT fk_employee_assignment_history_branch_org
        FOREIGN KEY (branch_id, organization_id)
        REFERENCES branches (id, organization_id),
    CONSTRAINT fk_employee_assignment_history_department_org
        FOREIGN KEY (department_id, organization_id)
        REFERENCES departments (id, organization_id),
    CONSTRAINT fk_employee_assignment_history_manager_org
        FOREIGN KEY (manager_id, organization_id)
        REFERENCES employees (id, organization_id),
    CONSTRAINT ck_employee_assignment_history_dates
        CHECK (effective_to IS NULL OR effective_to >= effective_from),
    CONSTRAINT ck_employee_assignment_history_current
        CHECK (NOT is_current OR effective_to IS NULL),
    CONSTRAINT uk_employee_assignment_history_start
        UNIQUE (employee_id, effective_from)
);

CREATE UNIQUE INDEX uk_employee_assignment_history_current
    ON employee_assignment_history (employee_id)
    WHERE is_current = true;

CREATE INDEX idx_employee_assignment_history_org_employee_start
    ON employee_assignment_history (organization_id, employee_id, effective_from DESC);

INSERT INTO employee_assignment_history (
    id,
    employee_id,
    organization_id,
    branch_id,
    department_id,
    manager_id,
    effective_from,
    effective_to,
    is_current,
    legacy_snapshot,
    created_at,
    updated_at
)
SELECT
    gen_random_uuid(),
    employee.id,
    employee.organization_id,
    employee.branch_id,
    employee.department_id,
    employee.manager_id,
    CURRENT_DATE,
    NULL,
    true,
    true,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
FROM employees employee
WHERE employee.status <> 'INACTIVE';
