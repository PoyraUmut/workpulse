ALTER TABLE payroll_legal_parameters
    ADD COLUMN meal_sgk_exemption_rate numeric(7,4) NOT NULL DEFAULT 23.6500;

UPDATE payroll_legal_parameters
SET effective_to = DATE '2026-04-30',
    updated_at = now()
WHERE tax_year = 2026
  AND effective_from = DATE '2026-01-01';

INSERT INTO payroll_legal_parameters (
    id, tax_year, effective_from, effective_to, minimum_wage_gross,
    sgk_daily_base_min, sgk_daily_base_max, employee_sgk_rate,
    employee_unemployment_rate, employer_sgk_rate, employer_unemployment_rate,
    stamp_tax_rate, meal_income_tax_exemption_daily,
    transport_income_tax_exemption_daily, meal_sgk_exemption_daily,
    employer_sgk_incentive_rate, employer_two_point_incentive_rate,
    employer_manufacturing_incentive_rate, support_employee_sgk_rate,
    support_employer_sgk_rate, meal_sgk_exemption_rate, created_at, updated_at
) VALUES (
    '38000000-0000-0000-0000-000000000001', 2026, DATE '2026-05-01', DATE '2026-12-31',
    33030.00, 1101.00, 9909.00, 14.0000, 1.0000, 23.7500, 2.0000,
    0.007590, 300.00, 158.00, 300.00,
    0.0000, 2.0000, 5.0000, 7.5000, 24.7500, 100.0000, now(), now()
);
