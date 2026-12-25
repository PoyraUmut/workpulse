ALTER TABLE employee_payroll_profiles
    ADD COLUMN previous_employer_tax_withheld_before_exemption numeric(14,2) NOT NULL DEFAULT 0.00;
