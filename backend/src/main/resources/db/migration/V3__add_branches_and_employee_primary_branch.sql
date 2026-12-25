CREATE TABLE branches (
    id uuid PRIMARY KEY,
    organization_id uuid NOT NULL,
    name varchar(100) NOT NULL,
    address varchar(255),
    phone varchar(20),
    status varchar(30) NOT NULL,
    created_at timestamp(6) without time zone NOT NULL,
    updated_at timestamp(6) without time zone NOT NULL,
    CONSTRAINT fk_branches_organization FOREIGN KEY (organization_id) REFERENCES organizations(id),
    CONSTRAINT ck_branches_status CHECK (status IN ('ACTIVE', 'PASSIVE')),
    CONSTRAINT uk_branches_organization_name UNIQUE (organization_id, name)
);

INSERT INTO branches (id, organization_id, name, status, created_at, updated_at)
SELECT gen_random_uuid(), id, 'Merkez', 'ACTIVE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM organizations;

ALTER TABLE employees ADD COLUMN branch_id uuid;

UPDATE employees e
SET branch_id = b.id
FROM branches b
WHERE b.organization_id = e.organization_id
  AND b.name = 'Merkez';

ALTER TABLE employees ALTER COLUMN branch_id SET NOT NULL;
ALTER TABLE employees
    ADD CONSTRAINT fk_employees_branch FOREIGN KEY (branch_id) REFERENCES branches(id);

CREATE INDEX idx_branches_organization ON branches (organization_id);
CREATE INDEX idx_employees_branch ON employees (branch_id);
