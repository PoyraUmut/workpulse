ALTER TABLE payroll_legal_parameters
    ADD COLUMN employer_two_point_incentive_rate numeric(7,4) NOT NULL DEFAULT 2.0000,
    ADD COLUMN employer_manufacturing_incentive_rate numeric(7,4) NOT NULL DEFAULT 5.0000,
    ADD COLUMN support_employee_sgk_rate numeric(7,4) NOT NULL DEFAULT 7.5000,
    ADD COLUMN support_employer_sgk_rate numeric(7,4) NOT NULL DEFAULT 24.7500;
