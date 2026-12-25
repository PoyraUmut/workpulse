ALTER TABLE payrolls
    ADD COLUMN meal_allowance numeric(12, 2) NOT NULL DEFAULT 0.00,
    ADD COLUMN transport_allowance numeric(12, 2) NOT NULL DEFAULT 0.00;
