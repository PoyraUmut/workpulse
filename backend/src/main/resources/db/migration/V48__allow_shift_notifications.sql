ALTER TABLE notifications
    DROP CONSTRAINT notifications_type_check;

ALTER TABLE notifications
    ADD CONSTRAINT notifications_type_check
        CHECK (
            type IN (
                'GENERAL',
                'SYSTEM',
                'LEAVE',
                'ATTENDANCE',
                'PAYROLL',
                'PERFORMANCE',
                'SUPPORT',
                'SHIFT'
            )
        );
