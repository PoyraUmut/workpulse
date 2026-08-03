ALTER TABLE organization_settings
    ADD COLUMN carry_over_leave BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE organization_settings
    ADD COLUMN max_carry_over_days INTEGER NOT NULL DEFAULT 0;

ALTER TABLE organization_settings
    ADD COLUMN automatic_payroll BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE organization_settings
    ADD COLUMN company_language VARCHAR(10) NOT NULL DEFAULT 'en';