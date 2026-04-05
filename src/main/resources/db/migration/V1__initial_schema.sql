CREATE TABLE tenants (
    tenant_id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE admin_users (
    user_id VARCHAR(64) PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    display_name VARCHAR(255) NOT NULL,
    roles_csv VARCHAR(512) NOT NULL,
    mfa_required BOOLEAN NOT NULL,
    status VARCHAR(32) NOT NULL,
    tenant_id VARCHAR(64),
    created_at TIMESTAMPTZ NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    failed_login_attempts INTEGER NOT NULL,
    locked_until TIMESTAMPTZ
);

CREATE TABLE admin_audit_events (
    event_id BIGSERIAL PRIMARY KEY,
    user_id VARCHAR(255) NOT NULL,
    action VARCHAR(128) NOT NULL,
    event_timestamp TIMESTAMPTZ NOT NULL,
    actor VARCHAR(64) NOT NULL
);

CREATE TABLE audit_records (
    record_id BIGSERIAL PRIMARY KEY,
    event_timestamp TIMESTAMPTZ NOT NULL,
    actor VARCHAR(128) NOT NULL,
    action VARCHAR(128) NOT NULL,
    resource_type VARCHAR(128) NOT NULL,
    resource_id VARCHAR(255) NOT NULL,
    details VARCHAR(2048) NOT NULL,
    previous_hash VARCHAR(128) NOT NULL,
    event_hash VARCHAR(128) NOT NULL
);

CREATE TABLE ca_state (
    state_key VARCHAR(64) PRIMARY KEY,
    payload BYTEA NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE clm_state (
    state_key VARCHAR(64) PRIMARY KEY,
    payload BYTEA NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE kms_state (
    state_key VARCHAR(64) PRIMARY KEY,
    payload BYTEA NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE reports_state (
    state_key VARCHAR(64) PRIMARY KEY,
    payload BYTEA NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
