CREATE TABLE certificate_authorities (
    ca_id VARCHAR(64) PRIMARY KEY,
    type VARCHAR(32) NOT NULL,
    name VARCHAR(255) NOT NULL,
    region VARCHAR(64) NOT NULL,
    status VARCHAR(64) NOT NULL,
    chain_status VARCHAR(64) NOT NULL,
    hsm_key_label VARCHAR(255) NOT NULL,
    parent_ca_id VARCHAR(64),
    hierarchy_path VARCHAR(1024) NOT NULL,
    workflow_id VARCHAR(64),
    csr_pem VARCHAR(4096),
    subject_dn_json VARCHAR(2048) NOT NULL,
    last_action VARCHAR(128) NOT NULL,
    last_action_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE certificate_profiles (
    profile_id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    usage VARCHAR(32) NOT NULL,
    key_algorithm VARCHAR(64) NOT NULL,
    validity_days INTEGER NOT NULL,
    version INTEGER NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    eku_json VARCHAR(2048) NOT NULL,
    extensions_json VARCHAR(4096) NOT NULL
);

CREATE INDEX idx_certificate_authorities_parent ON certificate_authorities (parent_ca_id);
CREATE INDEX idx_certificate_authorities_status ON certificate_authorities (status);
CREATE INDEX idx_certificate_profiles_status ON certificate_profiles (status);
