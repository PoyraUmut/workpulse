ALTER TABLE payroll_statutory_snapshots
    ADD COLUMN minimum_wage_income_tax_base numeric(14,2) NOT NULL DEFAULT 0.00;

UPDATE payroll_legal_parameters
SET employer_sgk_rate = 23.7500,
    updated_at = now()
WHERE tax_year = 2026
  AND effective_from = DATE '2026-01-01';

UPDATE payroll_statutory_snapshots s
SET minimum_wage_income_tax_base = GREATEST(
    ROUND((lp.minimum_wage_gross * s.worked_days / 30.00), 2)
    - ROUND((lp.minimum_wage_gross * s.worked_days / 30.00) * lp.employee_sgk_rate / 100.00, 2)
    - ROUND((lp.minimum_wage_gross * s.worked_days / 30.00) * lp.employee_unemployment_rate / 100.00, 2),
    0.00
)
FROM payroll_legal_parameters lp
JOIN payrolls p ON p.id = s.payroll_id
WHERE lp.tax_year = s.tax_year
  AND lp.effective_from <= p.payroll_period
  AND (lp.effective_to IS NULL OR lp.effective_to >= p.payroll_period);
