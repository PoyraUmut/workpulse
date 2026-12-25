ALTER TABLE documents
    ADD CONSTRAINT fk_documents_employee_org
    FOREIGN KEY (employee_id, organization_id)
    REFERENCES employees (id, organization_id);

ALTER TABLE invitation_tokens
    ADD CONSTRAINT fk_invitation_employee_org
    FOREIGN KEY (employee_id, organization_id)
    REFERENCES employees (id, organization_id);
