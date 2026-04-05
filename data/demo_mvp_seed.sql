-- Demo MVP seed data for the PKI/KMS portal.
-- This script is designed for PostgreSQL and is idempotent enough for repeated demo setup.
-- Run after Flyway migrations:
--   psql -d demo -f data/demo_mvp_seed.sql

BEGIN;

INSERT INTO tenants (tenant_id, name, status, created_at)
VALUES
    ('t_oem_a', 'OEM-A', 'ACTIVE', now() - interval '30 days'),
    ('t_supplier_a', 'SUPPLIER-A', 'ACTIVE', now() - interval '20 days')
ON CONFLICT (tenant_id) DO NOTHING;

INSERT INTO principals (principal_id, external_ref, display_name, principal_type, created_at)
VALUES
    ('u_demo_admin', 'demo.admin@example.com', 'Demo Admin', 'ADMIN_USER', now() - interval '20 days'),
    ('u_demo_ops', 'ops@example.com', 'Operations User', 'ADMIN_USER', now() - interval '12 days'),
    ('u_demo_auditor', 'auditor@example.com', 'Audit User', 'ADMIN_USER', now() - interval '10 days'),
    ('pr_sec_ops', 'sec.ops', 'Security Operations', 'EXTERNAL', now() - interval '10 days')
ON CONFLICT (principal_id) DO NOTHING;

INSERT INTO admin_users (
    user_id, email, display_name, roles_csv, mfa_required, status, tenant_id,
    created_at, password_hash, failed_login_attempts, locked_until
)
VALUES
    ('u_demo_admin', 'demo.admin@example.com', 'Demo Admin', 'PKI_ADMIN,SECURITY_OFFICER', true, 'ACTIVE', 't_oem_a',
        now() - interval '20 days', '$2a$10$N9qo8uLOickgx2ZMRZo5e.p8xK1Y0U8nyCLlcQFV3ayhtq/Y5cW6.', 0, NULL),
    ('u_demo_ops', 'ops@example.com', 'Operations User', 'KMS_ADMIN', true, 'ACTIVE', 't_oem_a',
        now() - interval '12 days', '$2a$10$N9qo8uLOickgx2ZMRZo5e.p8xK1Y0U8nyCLlcQFV3ayhtq/Y5cW6.', 0, NULL),
    ('u_demo_auditor', 'auditor@example.com', 'Audit User', 'AUDITOR', false, 'ACTIVE', 't_supplier_a',
        now() - interval '10 days', '$2a$10$N9qo8uLOickgx2ZMRZo5e.p8xK1Y0U8nyCLlcQFV3ayhtq/Y5cW6.', 0, NULL)
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO admin_user_roles (user_id, role_name)
VALUES
    ('u_demo_admin', 'PKI_ADMIN'),
    ('u_demo_admin', 'SECURITY_OFFICER'),
    ('u_demo_ops', 'KMS_ADMIN'),
    ('u_demo_auditor', 'AUDITOR')
ON CONFLICT DO NOTHING;

INSERT INTO certificate_profiles (
    profile_id, name, usage, key_algorithm, validity_days, version, status,
    created_at, updated_at, eku_json, extensions_json
)
VALUES
    ('p_ota_client', 'OTA Client Profile', 'CLIENT', 'ECDSA_P256', 365, 1, 'ACTIVE',
        now() - interval '18 days', now() - interval '3 days',
        '["CLIENT_AUTH","CODE_SIGNING"]',
        '{"subjectAltName":"DNS,URI","keyUsage":["DIGITAL_SIGNATURE"]}'),
    ('p_backend_tls', 'Backend TLS Profile', 'SERVER', 'RSA_3072', 397, 1, 'ACTIVE',
        now() - interval '16 days', now() - interval '4 days',
        '["SERVER_AUTH"]',
        '{"subjectAltName":"DNS","keyUsage":["DIGITAL_SIGNATURE","KEY_ENCIPHERMENT"]}')
ON CONFLICT (profile_id) DO NOTHING;

INSERT INTO approval_workflows (
    workflow_id, resource_type, resource_id, operation, required_approvals,
    approver_roles_csv, status, created_at, sla_at, completed_at,
    rejected_by, rejected_by_principal_id, rejection_reason
)
VALUES
    ('wf_demo_ca_01', 'CA', 'ca_root_demo', 'CREATE_ROOT_CA', 2,
        'PKI_ADMIN,SECURITY_OFFICER', 'PENDING', now() - interval '4 hours', now() + interval '20 hours', NULL,
        NULL, NULL, NULL),
    ('wf_demo_kms_01', 'KMS_KEY', 'key_demo_signing_01', 'GENERATE_KEY', 2,
        'KMS_ADMIN,SECURITY_OFFICER', 'APPROVED', now() - interval '5 days', now() - interval '4 days', now() - interval '4 days',
        NULL, NULL, NULL),
    ('wf_demo_cert_01', 'CERTIFICATE', 'cert_demo_001', 'ISSUE_CERTIFICATE', 2,
        'PKI_ADMIN,SECURITY_OFFICER', 'APPROVED', now() - interval '2 days', now() - interval '1 day', now() - interval '30 hours',
        NULL, NULL, NULL)
ON CONFLICT (workflow_id) DO NOTHING;

INSERT INTO approval_workflow_roles (workflow_id, role_name)
VALUES
    ('wf_demo_ca_01', 'PKI_ADMIN'),
    ('wf_demo_ca_01', 'SECURITY_OFFICER'),
    ('wf_demo_kms_01', 'KMS_ADMIN'),
    ('wf_demo_kms_01', 'SECURITY_OFFICER'),
    ('wf_demo_cert_01', 'PKI_ADMIN'),
    ('wf_demo_cert_01', 'SECURITY_OFFICER')
ON CONFLICT DO NOTHING;

INSERT INTO approval_actions (workflow_id, approver, approver_principal_id, role, approved_at, comment)
VALUES
    ('wf_demo_kms_01', 'ops@example.com', 'u_demo_ops', 'KMS_ADMIN', now() - interval '4 days 8 hours', 'Validated tenant usage'),
    ('wf_demo_kms_01', 'demo.admin@example.com', 'u_demo_admin', 'SECURITY_OFFICER', now() - interval '4 days 6 hours', 'Approved for active use'),
    ('wf_demo_cert_01', 'demo.admin@example.com', 'u_demo_admin', 'PKI_ADMIN', now() - interval '31 hours', 'Issuance request reviewed'),
    ('wf_demo_cert_01', 'sec.ops', 'pr_sec_ops', 'SECURITY_OFFICER', now() - interval '30 hours', 'Dual control complete')
ON CONFLICT DO NOTHING;

INSERT INTO certificate_authorities (
    ca_id, type, name, region, status, chain_status, hsm_key_label, parent_ca_id,
    hierarchy_path, workflow_id, csr_pem, subject_dn_json, last_action, last_action_at, created_at
)
VALUES
    ('ca_root_demo', 'ROOT', 'Demo Root CA', 'ap-south-1', 'ACTIVE', 'PUBLISHED', 'hsm-root-demo-01', NULL,
        '/Demo Root CA', 'wf_demo_ca_01', NULL,
        '{"CN":"Demo Root CA","O":"OEM-A","C":"IN"}', 'PUBLISH_CHAIN', now() - interval '10 days', now() - interval '14 days')
ON CONFLICT (ca_id) DO NOTHING;

INSERT INTO kms_policies (
    policy_id, tenant, version, status, version_note, allowed_algorithms_csv, rsa_min_bits,
    rsa_max_bits, allowed_curves_csv, approval_required_for_csv, created_at, activated_at,
    rules_json, rate_limits_json, allowed_roles_csv, environment, owner_app
)
VALUES
    ('pol_demo_01', 't_oem_a', 1, 'ACTIVE', 'Baseline OTA signing policy', 'RSA_3072,ECDSA_P256',
        2048, 4096, 'P256,P384', 'GENERATE_KEY,DECRYPT', now() - interval '9 days', now() - interval '8 days',
        '["ALLOW_SIGN","ALLOW_VERIFY"]', '{"signPerMinute":120,"decryptPerMinute":30}', 'KMS_ADMIN,SECURITY_OFFICER',
        'PROD', 'ota-signer'),
    ('pol_demo_02', 't_supplier_a', 1, 'DRAFT', 'Supplier client policy', 'ECDSA_P256',
        2048, 4096, 'P256', 'GENERATE_KEY', now() - interval '2 days', NULL,
        '["ALLOW_SIGN"]', '{"signPerMinute":40}', 'KMS_ADMIN', 'TEST', 'supplier-console')
ON CONFLICT (policy_id) DO NOTHING;

INSERT INTO kms_policy_allowed_algorithms (policy_id, algorithm)
VALUES
    ('pol_demo_01', 'RSA_3072'),
    ('pol_demo_01', 'ECDSA_P256'),
    ('pol_demo_02', 'ECDSA_P256')
ON CONFLICT DO NOTHING;

INSERT INTO kms_policy_allowed_curves (policy_id, curve_name)
VALUES
    ('pol_demo_01', 'P256'),
    ('pol_demo_01', 'P384'),
    ('pol_demo_02', 'P256')
ON CONFLICT DO NOTHING;

INSERT INTO kms_policy_allowed_roles (policy_id, role_name)
VALUES
    ('pol_demo_01', 'KMS_ADMIN'),
    ('pol_demo_01', 'SECURITY_OFFICER'),
    ('pol_demo_02', 'KMS_ADMIN')
ON CONFLICT DO NOTHING;

INSERT INTO kms_policy_approval_requirements (policy_id, operation_name)
VALUES
    ('pol_demo_01', 'GENERATE_KEY'),
    ('pol_demo_01', 'DECRYPT'),
    ('pol_demo_02', 'GENERATE_KEY')
ON CONFLICT DO NOTHING;

INSERT INTO kms_keys (
    key_id, alias, tenant, owner_app, environment, region, algorithm, key_size, curve_name, purpose, version,
    status, exportable, protection, hsm_backed, hsm_key_id, policy_id, workflow_id, last_used_at, created_at,
    updated_at, rotation_due_at, deletion_scheduled_at, last_operation, tags_json
)
VALUES
    ('key_demo_signing_01', 'ota-signing-main', 't_oem_a', 'ota-signer', 'PROD', 'ap-south-1', 'ECDSA', NULL, 'P256',
        'SIGN_VERIFY', 3, 'ACTIVE', false, 'HSM', true, 'hsm-key-demo-01', 'pol_demo_01', 'wf_demo_kms_01',
        now() - interval '3 hours', now() - interval '9 days', now() - interval '3 hours', now() + interval '86 days',
        NULL, 'SIGN', '{"team":"ota","tier":"critical"}'),
    ('key_demo_supplier_01', 'supplier-client-test', 't_supplier_a', 'supplier-console', 'TEST', 'eu-west-1', 'ECDSA', NULL, 'P256',
        'SIGN_VERIFY', 1, 'DISABLED', true, 'SOFTWARE', false, 'sw-key-demo-02', 'pol_demo_02', NULL,
        now() - interval '12 days', now() - interval '2 days', now() - interval '1 day', now() + interval '120 days',
        NULL, 'DISABLE', '{"team":"supplier","tier":"test"}')
ON CONFLICT (key_id) DO NOTHING;

INSERT INTO kms_crypto_operations (
    operation_id, key_id, alias, operation, status, requester, requester_principal_id, client_app,
    policy_decision, result_summary, created_at
)
VALUES
    ('op_demo_sign_01', 'key_demo_signing_01', 'ota-signing-main', 'SIGN', 'SUCCESS', 'ops@example.com', 'u_demo_ops',
        'ota-signer', 'ALLOW', 'Signed OTA manifest v42', now() - interval '3 hours'),
    ('op_demo_verify_01', 'key_demo_signing_01', 'ota-signing-main', 'VERIFY', 'SUCCESS', 'demo.admin@example.com', 'u_demo_admin',
        'ota-signer', 'ALLOW', 'Verified OTA manifest v42', now() - interval '2 hours')
ON CONFLICT (operation_id) DO NOTHING;

INSERT INTO enrollment_requests (
    request_id, device_id, profile_id, requester, requester_principal_id, kms_key_id,
    csr_pem, proof_challenge, proof_signature, state, certificate_serial, created_at, approved_at, workflow_id
)
VALUES
    ('req_demo_001', 'DEVICE-OTA-001', 'p_ota_client', 'demo.admin@example.com', 'u_demo_admin', 'key_demo_signing_01',
        '-----BEGIN CERTIFICATE REQUEST-----demo-device-001-----END CERTIFICATE REQUEST-----',
        'challenge-device-001', 'signed-challenge-device-001', 'ISSUED', NULL, now() - interval '33 hours', now() - interval '30 hours', 'wf_demo_cert_01')
ON CONFLICT (request_id) DO NOTHING;

INSERT INTO certificates (
    certificate_serial, device_id, request_id, status, previous_status, issued_at, expires_at,
    last_operation, last_operation_at, kms_key_id, certificate_pem
)
VALUES
    ('cert_demo_001', 'DEVICE-OTA-001', 'req_demo_001', 'ACTIVE', 'REQUESTED',
        now() - interval '30 hours', now() + interval '334 days', 'ISSUE_CERTIFICATE', now() - interval '30 hours',
        'key_demo_signing_01',
        '-----BEGIN CERTIFICATE-----demo-certificate-001-----END CERTIFICATE-----')
ON CONFLICT (certificate_serial) DO NOTHING;

UPDATE enrollment_requests
SET certificate_serial = 'cert_demo_001'
WHERE request_id = 'req_demo_001' AND certificate_serial IS NULL;

INSERT INTO generated_reports (
    report_id, report_type, export_format, generated_at, rows_json, content
)
VALUES
    ('rep_demo_01', 'certificate-issuance', 'CSV', now() - interval '8 hours',
        '[{"deviceId":"DEVICE-OTA-001","certificateSerial":"cert_demo_001","status":"ACTIVE"}]',
        convert_to('deviceId,certificateSerial,status\nDEVICE-OTA-001,cert_demo_001,ACTIVE\n', 'UTF8')),
    ('rep_demo_02', 'key-operations', 'PDF', now() - interval '4 hours',
        '[{"keyId":"key_demo_signing_01","operation":"SIGN","status":"SUCCESS"}]',
        convert_to('Demo PDF content for key operations report', 'UTF8'))
ON CONFLICT (report_id) DO NOTHING;

INSERT INTO scheduled_reports (
    schedule_id, schedule_name, report_type, export_format, filter_json, cadence, created_at, next_run_at
)
VALUES
    ('sch_demo_01', 'Daily Certificate Summary', 'certificate-issuance', 'CSV',
        '{"tenant":"t_oem_a","profile":"p_ota_client"}', 'DAILY', now() - interval '7 days', now() + interval '16 hours'),
    ('sch_demo_02', 'Weekly KMS Review', 'key-operations', 'PDF',
        '{"tenant":"t_oem_a"}', 'WEEKLY', now() - interval '5 days', now() + interval '3 days')
ON CONFLICT (schedule_id) DO NOTHING;

COMMIT;
