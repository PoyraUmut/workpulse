ALTER TABLE attendances ADD COLUMN early_departure_minutes integer NOT NULL DEFAULT 0;

ALTER TABLE attendances ADD CONSTRAINT chk_attendance_early_departure_nonnegative CHECK (early_departure_minutes >= 0);
