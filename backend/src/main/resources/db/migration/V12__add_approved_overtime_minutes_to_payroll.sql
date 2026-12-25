ALTER TABLE payrolls
    ADD COLUMN approved_overtime_minutes integer NOT NULL DEFAULT 0;

ALTER TABLE payrolls
    ADD CONSTRAINT ck_payroll_approved_overtime_minutes_non_negative
    CHECK (approved_overtime_minutes >= 0);
