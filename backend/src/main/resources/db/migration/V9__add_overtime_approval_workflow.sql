ALTER TABLE attendances
    ADD COLUMN overtime_approval_status varchar(30) NOT NULL DEFAULT 'NOT_APPLICABLE',
    ADD COLUMN overtime_decided_by_user_id uuid,
    ADD COLUMN overtime_decided_at timestamp(6) without time zone;

ALTER TABLE attendances
    ADD CONSTRAINT chk_attendance_overtime_approval_status CHECK (
        overtime_approval_status IN ('NOT_APPLICABLE', 'PENDING', 'APPROVED', 'REJECTED')
    ),
    ADD CONSTRAINT fk_attendance_overtime_decided_by FOREIGN KEY (overtime_decided_by_user_id) REFERENCES users(id);