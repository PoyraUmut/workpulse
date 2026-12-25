ALTER TABLE shifts
    ADD CONSTRAINT uk_shifts_id_organization UNIQUE (id, organization_id);

ALTER TABLE attendances
    ADD CONSTRAINT uk_attendances_id_employee UNIQUE (id, employee_id);

ALTER TABLE leave_requests
    ADD CONSTRAINT uk_leave_requests_id_employee UNIQUE (id, employee_id);

ALTER TABLE shift_assignments
    ADD CONSTRAINT fk_shift_assignment_employee_org
    FOREIGN KEY (employee_id, organization_id)
    REFERENCES employees (id, organization_id);

ALTER TABLE shift_assignments
    ADD CONSTRAINT fk_shift_assignment_shift_org
    FOREIGN KEY (shift_id, organization_id)
    REFERENCES shifts (id, organization_id);

ALTER TABLE attendance_correction_requests
    ADD CONSTRAINT fk_attendance_correction_employee_org
    FOREIGN KEY (employee_id, organization_id)
    REFERENCES employees (id, organization_id);

ALTER TABLE attendance_correction_requests
    ADD CONSTRAINT fk_attendance_correction_attendance_employee
    FOREIGN KEY (attendance_id, employee_id)
    REFERENCES attendances (id, employee_id);

ALTER TABLE leave_balance_entries
    ADD CONSTRAINT fk_leave_balance_employee_org
    FOREIGN KEY (employee_id, organization_id)
    REFERENCES employees (id, organization_id);

ALTER TABLE leave_balance_entries
    ADD CONSTRAINT fk_leave_balance_request_employee
    FOREIGN KEY (leave_request_id, employee_id)
    REFERENCES leave_requests (id, employee_id);
