ALTER TABLE employees
    ADD COLUMN work_mode varchar(20) NOT NULL DEFAULT 'SHIFT';

ALTER TABLE employees
    ADD CONSTRAINT chk_employees_work_mode
    CHECK (work_mode IN ('STANDARD', 'SHIFT', 'FLEXIBLE', 'REMOTE'));
