ALTER TABLE employees
    ADD CONSTRAINT uk_employees_id_organization UNIQUE (id, organization_id);

ALTER TABLE payrolls
    ADD CONSTRAINT uk_payrolls_id_employee UNIQUE (id, employee_id);

ALTER TABLE employee_salary_history
    ADD CONSTRAINT fk_salary_history_employee_org
    FOREIGN KEY (employee_id, organization_id)
    REFERENCES employees (id, organization_id);

ALTER TABLE employee_payroll_profiles
    ADD CONSTRAINT fk_employee_payroll_profile_employee_org
    FOREIGN KEY (employee_id, organization_id)
    REFERENCES employees (id, organization_id);

ALTER TABLE payroll_adjustments
    ADD CONSTRAINT fk_payroll_adjustment_employee_org
    FOREIGN KEY (employee_id, organization_id)
    REFERENCES employees (id, organization_id);

ALTER TABLE payroll_adjustments
    ADD CONSTRAINT fk_payroll_adjustment_original_payroll_employee
    FOREIGN KEY (original_payroll_id, employee_id)
    REFERENCES payrolls (id, employee_id);

ALTER TABLE payroll_adjustments
    ADD CONSTRAINT fk_payroll_adjustment_applied_payroll_employee
    FOREIGN KEY (applied_payroll_id, employee_id)
    REFERENCES payrolls (id, employee_id);
