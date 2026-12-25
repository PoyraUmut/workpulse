CREATE EXTENSION IF NOT EXISTS btree_gist;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM shift_assignments first_assignment
        JOIN shift_assignments second_assignment
          ON first_assignment.employee_id = second_assignment.employee_id
         AND first_assignment.organization_id = second_assignment.organization_id
         AND first_assignment.id < second_assignment.id
         AND first_assignment.start_at < second_assignment.end_at
         AND first_assignment.end_at > second_assignment.start_at
        WHERE first_assignment.active = true
          AND second_assignment.active = true
    ) THEN
        RAISE EXCEPTION 'Cannot enforce shift assignment overlap constraint: existing active overlapping assignments must be resolved first.';
    END IF;
END;
$$;

ALTER TABLE shift_assignments
    ADD CONSTRAINT ex_shift_assignment_no_active_overlap
    EXCLUDE USING gist (
        organization_id WITH =,
        employee_id WITH =,
        tsrange(start_at, end_at, '[)') WITH &&
    )
    WHERE (active = true);
