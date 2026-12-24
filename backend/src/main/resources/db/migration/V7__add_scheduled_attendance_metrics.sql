ALTER TABLE attendances
    ADD COLUMN scheduled_start_at timestamp(6) without time zone,
    ADD COLUMN scheduled_end_at timestamp(6) without time zone,
    ADD COLUMN late_minutes integer NOT NULL DEFAULT 0;

ALTER TABLE attendances
    ADD CONSTRAINT chk_attendance_late_minutes_nonnegative CHECK (late_minutes >= 0),
    ADD CONSTRAINT chk_attendance_overtime_minutes_nonnegative CHECK (overtime_minutes >= 0),
    ADD CONSTRAINT chk_attendance_scheduled_interval CHECK (
        (scheduled_start_at IS NULL AND scheduled_end_at IS NULL)
        OR (scheduled_start_at IS NOT NULL AND scheduled_end_at IS NOT NULL AND scheduled_end_at > scheduled_start_at)
    );