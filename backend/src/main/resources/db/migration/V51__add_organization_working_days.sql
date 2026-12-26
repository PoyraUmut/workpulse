ALTER TABLE organization_settings
    ADD COLUMN working_days varchar(50) NOT NULL DEFAULT 'MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY';

ALTER TABLE organization_settings
    ADD CONSTRAINT chk_organization_settings_working_days
    CHECK (
        working_days <> ''
        AND working_days !~ '(^,|,,|,$)'
        AND working_days ~ '^(MONDAY|TUESDAY|WEDNESDAY|THURSDAY|FRIDAY|SATURDAY|SUNDAY)(,(MONDAY|TUESDAY|WEDNESDAY|THURSDAY|FRIDAY|SATURDAY|SUNDAY))*$'
    );
