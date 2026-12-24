ALTER TABLE attendances
    ADD COLUMN scheduled_break_minutes integer,
    ADD COLUMN actual_break_minutes integer NOT NULL DEFAULT 0,
    ADD COLUMN break_started_at timestamp(6) without time zone;

ALTER TABLE attendances
    ADD CONSTRAINT chk_attendance_actual_break_nonnegative CHECK (actual_break_minutes >= 0),
    ADD CONSTRAINT chk_attendance_scheduled_break_nonnegative CHECK (
        scheduled_break_minutes IS NULL OR scheduled_break_minutes >= 0
    );