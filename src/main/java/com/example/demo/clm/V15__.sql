CREATE TABLE certificates
(
    certificate_serial VARCHAR(128)  NOT NULL,
    device_id          VARCHAR(255)  NOT NULL,
    request_id         VARCHAR(64)   NOT NULL,
    status             VARCHAR(64)   NOT NULL,
    previous_status    VARCHAR(64),
    issued_at          TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    expires_at         TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    last_operation     VARCHAR(128)  NOT NULL,
    last_operation_at  TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    kms_key_id         VARCHAR(128)  NOT NULL,
    certificate_pem    VARCHAR(8192) NOT NULL,
    CONSTRAINT pk_certificates PRIMARY KEY (certificate_serial)
);