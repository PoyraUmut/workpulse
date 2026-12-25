ALTER TABLE payroll_statutory_snapshots
    ADD COLUMN minimum_wage_income_tax_base numeric(14,2) NOT NULL DEFAULT 0.00;

UPDATE payroll_legal_parameters
SET employer_sgk_rate = 23.7500,
    updated_at = now()
WHERE tax_year = 2026
  AND effective_from = DATE '2026-01-01';
