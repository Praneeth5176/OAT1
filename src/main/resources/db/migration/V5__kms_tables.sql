CREATE TABLE kms_policies (
    policy_id VARCHAR(64) PRIMARY KEY,
    tenant VARCHAR(255) NOT NULL,
    version INTEGER NOT NULL,
    status VARCHAR(32) NOT NULL,
    version_note VARCHAR(512) NOT NULL,
    allowed_algorithms_csv VARCHAR(512) NOT NULL,
    rsa_min_bits INTEGER NOT NULL,
    rsa_max_bits INTEGER NOT NULL,
    allowed_curves_csv VARCHAR(512) NOT NULL,
    approval_required_for_csv VARCHAR(512) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    activated_at TIMESTAMPTZ,
    rules_json VARCHAR(8192) NOT NULL,
    rate_limits_json VARCHAR(4096) NOT NULL,
    allowed_roles_csv VARCHAR(512) NOT NULL,
    environment VARCHAR(64) NOT NULL,
    owner_app VARCHAR(255) NOT NULL
);

CREATE TABLE kms_keys (
    key_id VARCHAR(64) PRIMARY KEY,
    alias VARCHAR(255) NOT NULL,
    tenant VARCHAR(255) NOT NULL,
    owner_app VARCHAR(255) NOT NULL,
    environment VARCHAR(64) NOT NULL,
    region VARCHAR(64) NOT NULL,
    algorithm VARCHAR(64) NOT NULL,
    key_size INTEGER,
    curve_name VARCHAR(32),
    purpose VARCHAR(64) NOT NULL,
    version INTEGER NOT NULL,
    status VARCHAR(32) NOT NULL,
    exportable BOOLEAN NOT NULL,
    protection VARCHAR(64) NOT NULL,
    hsm_backed BOOLEAN NOT NULL,
    hsm_key_id VARCHAR(128) NOT NULL,
    policy_id VARCHAR(64),
    workflow_id VARCHAR(64),
    last_used_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    rotation_due_at TIMESTAMPTZ,
    deletion_scheduled_at TIMESTAMPTZ,
    last_operation VARCHAR(128) NOT NULL,
    tags_json VARCHAR(4096) NOT NULL
);

CREATE TABLE kms_crypto_operations (
    operation_id VARCHAR(64) PRIMARY KEY,
    key_id VARCHAR(64) NOT NULL,
    alias VARCHAR(255) NOT NULL,
    operation VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    requester VARCHAR(255) NOT NULL,
    client_app VARCHAR(255) NOT NULL,
    policy_decision VARCHAR(255) NOT NULL,
    result_summary VARCHAR(1024) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_kms_keys_status ON kms_keys (status);
CREATE INDEX idx_kms_keys_policy ON kms_keys (policy_id);
CREATE INDEX idx_kms_policies_tenant_env ON kms_policies (tenant, environment, status);
CREATE INDEX idx_kms_ops_key_created ON kms_crypto_operations (key_id, created_at);
