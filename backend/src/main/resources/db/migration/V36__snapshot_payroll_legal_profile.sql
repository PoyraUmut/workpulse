ALTER TABLE payroll_statutory_snapshots
    ADD COLUMN legal_parameter_id uuid REFERENCES payroll_legal_parameters(id),
    ADD COLUMN insurance_type varchar(40) NOT NULL DEFAULT 'STANDARD_4A',
    ADD COLUMN employer_incentive varchar(40) NOT NULL DEFAULT 'NONE',
    ADD COLUMN meal_payment_type varchar(30) NOT NULL DEFAULT 'CASH',
    ADD COLUMN transport_payment_type varchar(40) NOT NULL DEFAULT 'CASH',
    ADD COLUMN minimum_wage_exemption_enabled boolean NOT NULL DEFAULT true,
    ADD COLUMN previous_employer_tax_year integer,
    ADD COLUMN previous_employer_cumulative_tax_base numeric(14,2) NOT NULL DEFAULT 0.00,
    ADD COLUMN previous_employer_tax_withheld_before_exemption numeric(14,2) NOT NULL DEFAULT 0.00;
