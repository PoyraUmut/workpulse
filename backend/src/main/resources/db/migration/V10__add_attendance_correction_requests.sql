CREATE TABLE attendance_correction_requests (
    id uuid PRIMARY KEY,
    attendance_id uuid NOT NULL,
    employee_id uuid NOT NULL,
    organization_id uuid NOT NULL,
    requested_check_in timestamp(6) without time zone NOT NULL,
    requested_check_out timestamp(6) without time zone NOT NULL,
    reason varchar(500) NOT NULL,
    status varchar(30) NOT NULL DEFAULT 'PENDING',
    decided_by_user_id uuid,
    decided_at timestamp(6) without time zone,
    decision_note varchar(500),
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    CONSTRAINT fk_attendance_correction_attendance FOREIGN KEY (attendance_id) REFERENCES attendances(id),
    CONSTRAINT fk_attendance_correction_employee FOREIGN KEY (employee_id) REFERENCES employees(id),
    CONSTRAINT fk_attendance_correction_organization FOREIGN KEY (organization_id) REFERENCES organizations(id),
    CONSTRAINT fk_attendance_correction_decider FOREIGN KEY (decided_by_user_id) REFERENCES users(id),
    CONSTRAINT chk_attendance_correction_interval CHECK (requested_check_out > requested_check_in),
    CONSTRAINT chk_attendance_correction_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED'))
);

CREATE UNIQUE INDEX uk_attendance_correction_pending
    ON attendance_correction_requests (attendance_id)
    WHERE status = 'PENDING';

CREATE INDEX idx_attendance_correction_employee
    ON attendance_correction_requests (employee_id, created_at DESC);

CREATE INDEX idx_attendance_correction_organization_status
    ON attendance_correction_requests (organization_id, status, created_at);