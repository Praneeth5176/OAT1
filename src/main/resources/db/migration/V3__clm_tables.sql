CREATE TABLE enrollment_requests (
    request_id VARCHAR(64) PRIMARY KEY,
    device_id VARCHAR(255) NOT NULL,
    profile_id VARCHAR(128) NOT NULL,
    requester VARCHAR(255) NOT NULL,
    kms_key_id VARCHAR(128) NOT NULL,
    csr_pem VARCHAR(4096) NOT NULL,
    proof_challenge VARCHAR(512) NOT NULL,
    proof_signature VARCHAR(1024) NOT NULL,
    state VARCHAR(64) NOT NULL,
    certificate_serial VARCHAR(128),
    created_at TIMESTAMPTZ NOT NULL,
    approved_at TIMESTAMPTZ,
    workflow_id VARCHAR(64)
);

CREATE TABLE certificates (
    certificate_serial VARCHAR(128) PRIMARY KEY,
    device_id VARCHAR(255) NOT NULL,
    request_id VARCHAR(64) NOT NULL,
    status VARCHAR(64) NOT NULL,
    previous_status VARCHAR(64),
    issued_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    last_operation VARCHAR(128) NOT NULL,
    last_operation_at TIMESTAMPTZ NOT NULL,
    kms_key_id VARCHAR(128) NOT NULL,
    certificate_pem VARCHAR(8192) NOT NULL
);

CREATE TABLE pending_certificate_operations (
    operation_id VARCHAR(64) PRIMARY KEY,
    certificate_serial VARCHAR(128) NOT NULL,
    target_state VARCHAR(64) NOT NULL,
    reason VARCHAR(1024) NOT NULL,
    requested_by VARCHAR(255) NOT NULL,
    comment VARCHAR(1024),
    replacement_serial VARCHAR(128),
    replacement_kms_key_id VARCHAR(128),
    replacement_certificate_pem VARCHAR(8192)
);

CREATE INDEX idx_enrollment_requests_state ON enrollment_requests (state);
CREATE INDEX idx_certificates_status ON certificates (status);
CREATE INDEX idx_certificates_request ON certificates (request_id);
