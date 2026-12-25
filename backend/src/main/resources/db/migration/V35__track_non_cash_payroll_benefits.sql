ALTER TABLE payroll_statutory_snapshots
    ADD COLUMN non_cash_benefits numeric(14,2) NOT NULL DEFAULT 0.00;
