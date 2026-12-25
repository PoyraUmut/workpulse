CREATE TABLE shift_assignments (
    id uuid PRIMARY KEY,
    employee_id uuid NOT NULL,
    shift_id uuid NOT NULL,
    organization_id uuid NOT NULL,
    start_at timestamp(6) without time zone NOT NULL,
    end_at timestamp(6) without time zone NOT NULL,
    active boolean NOT NULL DEFAULT true,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    CONSTRAINT fk_shift_assignment_employee FOREIGN KEY (employee_id) REFERENCES employees(id),
    CONSTRAINT fk_shift_assignment_shift FOREIGN KEY (shift_id) REFERENCES shifts(id),
    CONSTRAINT fk_shift_assignment_organization FOREIGN KEY (organization_id) REFERENCES organizations(id),
    CONSTRAINT chk_shift_assignment_interval CHECK (end_at > start_at)
);

CREATE INDEX idx_shift_assignment_employee_period
    ON shift_assignments (employee_id, start_at, end_at);

CREATE INDEX idx_shift_assignment_organization_period
    ON shift_assignments (organization_id, start_at, end_at);

CREATE INDEX idx_shift_assignment_active
    ON shift_assignments (active);