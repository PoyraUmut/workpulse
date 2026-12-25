ALTER TABLE departments
    ADD CONSTRAINT uk_departments_id_organization UNIQUE (id, organization_id);

ALTER TABLE branches
    ADD CONSTRAINT uk_branches_id_organization UNIQUE (id, organization_id);

ALTER TABLE employees
    ADD CONSTRAINT fk_employees_department_org
    FOREIGN KEY (department_id, organization_id)
    REFERENCES departments (id, organization_id);

ALTER TABLE employees
    ADD CONSTRAINT fk_employees_branch_org
    FOREIGN KEY (branch_id, organization_id)
    REFERENCES branches (id, organization_id);

ALTER TABLE employees
    ADD CONSTRAINT fk_employees_manager_org
    FOREIGN KEY (manager_id, organization_id)
    REFERENCES employees (id, organization_id);
