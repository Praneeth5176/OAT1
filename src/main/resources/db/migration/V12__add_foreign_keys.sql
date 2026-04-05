UPDATE admin_users au
SET tenant_id = t.tenant_id
FROM tenants t
WHERE au.tenant_id IS NOT NULL
  AND au.tenant_id = t.name
  AND au.tenant_id <> t.tenant_id;

INSERT INTO tenants (tenant_id, name, status, created_at)
SELECT DISTINCT au.tenant_id, au.tenant_id, 'ACTIVE', CURRENT_TIMESTAMP
FROM admin_users au
LEFT JOIN tenants t ON t.tenant_id = au.tenant_id
WHERE au.tenant_id IS NOT NULL
  AND t.tenant_id IS NULL;

ALTER TABLE admin_users
    ADD CONSTRAINT fk_admin_users_tenant
        FOREIGN KEY (tenant_id) REFERENCES tenants (tenant_id);

ALTER TABLE approval_actions
    ADD CONSTRAINT fk_approval_actions_workflow
        FOREIGN KEY (workflow_id) REFERENCES approval_workflows (workflow_id) ON DELETE CASCADE;

ALTER TABLE certificate_authorities
    ADD CONSTRAINT fk_certificate_authorities_parent
        FOREIGN KEY (parent_ca_id) REFERENCES certificate_authorities (ca_id),
    ADD CONSTRAINT fk_certificate_authorities_workflow
        FOREIGN KEY (workflow_id) REFERENCES approval_workflows (workflow_id);

ALTER TABLE enrollment_requests
    ADD CONSTRAINT fk_enrollment_requests_profile
        FOREIGN KEY (profile_id) REFERENCES certificate_profiles (profile_id),
    ADD CONSTRAINT fk_enrollment_requests_kms_key
        FOREIGN KEY (kms_key_id) REFERENCES kms_keys (key_id),
    ADD CONSTRAINT fk_enrollment_requests_certificate
        FOREIGN KEY (certificate_serial) REFERENCES certificates (certificate_serial),
    ADD CONSTRAINT fk_enrollment_requests_workflow
        FOREIGN KEY (workflow_id) REFERENCES approval_workflows (workflow_id);

ALTER TABLE certificates
    ADD CONSTRAINT fk_certificates_request
        FOREIGN KEY (request_id) REFERENCES enrollment_requests (request_id),
    ADD CONSTRAINT fk_certificates_kms_key
        FOREIGN KEY (kms_key_id) REFERENCES kms_keys (key_id);

ALTER TABLE kms_keys
    ADD CONSTRAINT fk_kms_keys_policy
        FOREIGN KEY (policy_id) REFERENCES kms_policies (policy_id),
    ADD CONSTRAINT fk_kms_keys_workflow
        FOREIGN KEY (workflow_id) REFERENCES approval_workflows (workflow_id);

ALTER TABLE kms_crypto_operations
    ADD CONSTRAINT fk_kms_crypto_operations_key
        FOREIGN KEY (key_id) REFERENCES kms_keys (key_id);

ALTER TABLE pending_certificate_operations
    ADD CONSTRAINT fk_pending_certificate_operations_certificate
        FOREIGN KEY (certificate_serial) REFERENCES certificates (certificate_serial),
    ADD CONSTRAINT fk_pending_certificate_operations_replacement_certificate
        FOREIGN KEY (replacement_serial) REFERENCES certificates (certificate_serial),
    ADD CONSTRAINT fk_pending_certificate_operations_replacement_key
        FOREIGN KEY (replacement_kms_key_id) REFERENCES kms_keys (key_id);
