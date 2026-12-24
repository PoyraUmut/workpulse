ALTER TABLE employees
    ADD COLUMN manager_id uuid;

ALTER TABLE employees
    ADD CONSTRAINT fk_employees_manager
    FOREIGN KEY (manager_id) REFERENCES employees(id);

CREATE INDEX idx_employees_manager ON employees (manager_id);
