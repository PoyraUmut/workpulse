ALTER TABLE users
    ADD COLUMN is_organization_owner BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE users AS target
SET is_organization_owner = TRUE
FROM (
    SELECT DISTINCT ON (organization_id) id
    FROM users
    WHERE role = 'ADMIN'
    ORDER BY organization_id, created_at ASC, id ASC
) AS owners
WHERE target.id = owners.id;
