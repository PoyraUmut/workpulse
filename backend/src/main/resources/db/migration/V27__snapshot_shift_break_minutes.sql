ALTER TABLE shift_assignments ADD COLUMN break_minutes integer NOT NULL DEFAULT 0;

UPDATE shift_assignments assignment
SET break_minutes = shift.break_minutes
FROM shifts shift
WHERE assignment.shift_id = shift.id;
