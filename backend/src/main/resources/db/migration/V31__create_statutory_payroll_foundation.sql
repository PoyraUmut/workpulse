CREATE TABLE payroll_legal_parameters (
    id uuid PRIMARY KEY,
    tax_year integer NOT NULL,
    effective_from date NOT NULL,
    effective_to date,
    minimum_wage_gross numeric(12,2) NOT NULL,
    sgk_daily_base_min numeric(12,2) NOT NULL,
    sgk_daily_base_max numeric(12,2) NOT NULL,
    employee_sgk_rate numeric(7,4) NOT NULL,
    employee_unemployment_rate numeric(7,4) NOT NULL,
    employer_sgk_rate numeric(7,4) NOT NULL,
    employer_unemployment_rate numeric(7,4) NOT NULL,
    stamp_tax_rate numeric(9,6) NOT NULL,
    meal_income_tax_exemption_daily numeric(12,2) NOT NULL,
    transport_income_tax_exemption_daily numeric(12,2) NOT NULL,
    meal_sgk_exemption_daily numeric(12,2) NOT NULL,
    employer_sgk_incentive_rate numeric(7,4) NOT NULL DEFAULT 0,
    created_at timestamp(6) NOT NULL,
    updated_at timestamp(6) NOT NULL,
    CONSTRAINT uk_payroll_legal_parameter_year UNIQUE (tax_year, effective_from),
    CONSTRAINT ck_payroll_legal_parameter_dates CHECK (effective_to IS NULL OR effective_to >= effective_from)
);

CREATE TABLE payroll_tax_brackets (
    id uuid PRIMARY KEY,
    tax_year integer NOT NULL,
    bracket_order integer NOT NULL,
    lower_bound numeric(14,2) NOT NULL,
    upper_bound numeric(14,2),
    rate numeric(7,4) NOT NULL,
    base_tax numeric(14,2) NOT NULL,
    created_at timestamp(6) NOT NULL,
    updated_at timestamp(6) NOT NULL,
    CONSTRAINT uk_payroll_tax_bracket_year_order UNIQUE (tax_year, bracket_order),
    CONSTRAINT ck_payroll_tax_bracket_range CHECK (upper_bound IS NULL OR upper_bound > lower_bound)
);

CREATE INDEX idx_payroll_tax_bracket_year ON payroll_tax_brackets(tax_year, lower_bound);
CREATE INDEX idx_payroll_legal_parameter_effective ON payroll_legal_parameters(effective_from, effective_to);

CREATE TABLE employee_payroll_profiles (
    id uuid PRIMARY KEY,
    employee_id uuid NOT NULL UNIQUE REFERENCES employees(id),
    organization_id uuid NOT NULL REFERENCES organizations(id),
    insurance_type varchar(40) NOT NULL DEFAULT 'STANDARD_4A',
    employer_incentive varchar(40) NOT NULL DEFAULT 'NONE',
    meal_payment_type varchar(30) NOT NULL DEFAULT 'CASH',
    transport_payment_type varchar(40) NOT NULL DEFAULT 'CASH',
    worked_days integer NOT NULL DEFAULT 30,
    previous_employer_cumulative_tax_base numeric(14,2) NOT NULL DEFAULT 0,
    previous_employer_tax_year integer,
    created_at timestamp(6) NOT NULL,
    updated_at timestamp(6) NOT NULL,
    CONSTRAINT ck_employee_payroll_worked_days CHECK (worked_days BETWEEN 0 AND 30),
    CONSTRAINT ck_employee_payroll_insurance_type CHECK (insurance_type IN ('STANDARD_4A', 'SOCIAL_SECURITY_SUPPORT')),
    CONSTRAINT ck_employee_payroll_incentive CHECK (employer_incentive IN ('NONE', 'TWO_POINT', 'FIVE_POINT_MANUFACTURING')),
    CONSTRAINT ck_employee_payroll_meal_type CHECK (meal_payment_type IN ('CASH', 'MEAL_CARD', 'ON_PREMISES')),
    CONSTRAINT ck_employee_payroll_transport_type CHECK (transport_payment_type IN ('CASH', 'PUBLIC_TRANSPORT_CARD', 'EMPLOYER_TRANSPORT'))
);

CREATE INDEX idx_employee_payroll_profile_org ON employee_payroll_profiles(organization_id);

CREATE TABLE payroll_statutory_snapshots (
    id uuid PRIMARY KEY,
    payroll_id uuid NOT NULL UNIQUE REFERENCES payrolls(id),
    tax_year integer NOT NULL,
    worked_days integer NOT NULL,
    gross_earnings numeric(14,2) NOT NULL,
    sgk_base numeric(14,2) NOT NULL,
    employee_sgk numeric(14,2) NOT NULL,
    employee_unemployment numeric(14,2) NOT NULL,
    income_tax_base numeric(14,2) NOT NULL,
    cumulative_income_tax_base numeric(14,2) NOT NULL,
    income_tax_before_exemption numeric(14,2) NOT NULL,
    minimum_wage_income_tax_exemption numeric(14,2) NOT NULL,
    income_tax numeric(14,2) NOT NULL,
    stamp_tax_before_exemption numeric(14,2) NOT NULL,
    minimum_wage_stamp_tax_exemption numeric(14,2) NOT NULL,
    stamp_tax numeric(14,2) NOT NULL,
    employer_sgk numeric(14,2) NOT NULL,
    employer_unemployment numeric(14,2) NOT NULL,
    employer_incentive_amount numeric(14,2) NOT NULL,
    employer_total_cost numeric(14,2) NOT NULL,
    calculated_at timestamp(6) NOT NULL,
    created_at timestamp(6) NOT NULL,
    updated_at timestamp(6) NOT NULL
);

INSERT INTO payroll_legal_parameters (
    id, tax_year, effective_from, effective_to, minimum_wage_gross,
    sgk_daily_base_min, sgk_daily_base_max, employee_sgk_rate,
    employee_unemployment_rate, employer_sgk_rate, employer_unemployment_rate,
    stamp_tax_rate, meal_income_tax_exemption_daily,
    transport_income_tax_exemption_daily, meal_sgk_exemption_daily,
    employer_sgk_incentive_rate, created_at, updated_at
) VALUES (
    '31000000-0000-0000-0000-000000000001', 2026, '2026-01-01', '2026-12-31',
    33030.00, 1101.00, 9909.00, 14.0000, 1.0000, 21.7500, 2.0000,
    0.007590, 300.00, 158.00, 158.00, 0.0000, now(), now()
);

INSERT INTO payroll_tax_brackets (
    id, tax_year, bracket_order, lower_bound, upper_bound, rate, base_tax, created_at, updated_at
) VALUES
    ('31000000-0000-0000-0000-000000000011', 2026, 1, 0.00, 190000.00, 15.0000, 0.00, now(), now()),
    ('31000000-0000-0000-0000-000000000012', 2026, 2, 190000.00, 400000.00, 20.0000, 28500.00, now(), now()),
    ('31000000-0000-0000-0000-000000000013', 2026, 3, 400000.00, 1500000.00, 27.0000, 70500.00, now(), now()),
    ('31000000-0000-0000-0000-000000000014', 2026, 4, 1500000.00, 5300000.00, 35.0000, 367500.00, now(), now()),
    ('31000000-0000-0000-0000-000000000015', 2026, 5, 5300000.00, NULL, 40.0000, 1697500.00, now(), now());

ALTER TABLE payrolls
    ADD COLUMN IF NOT EXISTS statutory_net_salary numeric(14,2),
    ADD COLUMN IF NOT EXISTS employer_total_cost numeric(14,2);
