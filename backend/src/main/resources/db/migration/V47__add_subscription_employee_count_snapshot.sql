ALTER TABLE subscription_payments
    ADD COLUMN period_start timestamp(6),
    ADD COLUMN period_end timestamp(6),
    ADD COLUMN employee_count_snapshot integer,
    ADD COLUMN employee_count_captured_at timestamp(6);

ALTER TABLE subscription_payments
    ADD CONSTRAINT ck_subscription_payment_period_dates
        CHECK (
            (period_start IS NULL AND period_end IS NULL)
            OR (period_start IS NOT NULL AND period_end > period_start)
        ),
    ADD CONSTRAINT ck_subscription_payment_approved_period
        CHECK (
            status <> 'APPROVED'
            OR (period_start IS NOT NULL AND period_end IS NOT NULL)
        ),
    ADD CONSTRAINT ck_subscription_payment_employee_count
        CHECK (
            (employee_count_snapshot IS NULL AND employee_count_captured_at IS NULL)
            OR (employee_count_snapshot IS NOT NULL
                AND employee_count_snapshot >= 0
                AND employee_count_captured_at IS NOT NULL)
        );
