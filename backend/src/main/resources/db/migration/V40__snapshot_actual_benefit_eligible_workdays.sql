ALTER TABLE payroll_statutory_snapshots
    ADD COLUMN meal_eligible_days integer NOT NULL DEFAULT 0,
    ADD COLUMN meal_eligible_days_before_change integer NOT NULL DEFAULT 0,
    ADD COLUMN meal_eligible_days_after_change integer NOT NULL DEFAULT 0,
    ADD COLUMN transport_eligible_days integer NOT NULL DEFAULT 0;

UPDATE payroll_statutory_snapshots s
SET meal_eligible_days = s.worked_days,
    meal_eligible_days_before_change = CASE
        WHEN p.payroll_period < DATE '2026-04-01' OR p.payroll_period = DATE '2026-04-01' THEN s.worked_days
        ELSE 0
    END,
    meal_eligible_days_after_change = CASE
        WHEN p.payroll_period >= DATE '2026-05-01' THEN s.worked_days
        ELSE 0
    END,
    transport_eligible_days = s.worked_days
FROM payrolls p
WHERE p.id = s.payroll_id;
