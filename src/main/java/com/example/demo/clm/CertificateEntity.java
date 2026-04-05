package com.example.demo.clm;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "certificates", schema = "public")
public class CertificateEntity {

    @Id
    @Column(name = "certificate_serial", nullable = false, length = 128)
    private String serial;

    @Column(name = "device_id", nullable = false, length = 255)
    private String deviceId;

    @Column(name = "request_id", nullable = false, length = 64)
    private String requestId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "request_id", referencedColumnName = "request_id", insertable = false, updatable = false)
    private EnrollmentRequestEntity request;

    @Column(name = "status", nullable = false, length = 64)
    private String status;

    @Column(name = "previous_status", length = 64)
    private String previousStatus;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "last_operation", nullable = false, length = 128)
    private String lastOperation;

    @Column(name = "last_operation_at", nullable = false)
    private Instant lastOperationAt;

    @Column(name = "kms_key_id", nullable = false, length = 128)
    private String kmsKeyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "kms_key_id", referencedColumnName = "key_id", insertable = false, updatable = false)
    private com.example.demo.kms.KmsKeyEntity kmsKey;

    @Column(name = "certificate_pem", nullable = false, length = 8192)
    private String certificatePem;

    @OneToMany(mappedBy = "certificate")
    private List<EnrollmentRequestEntity> linkedRequests = new ArrayList<>();

    @OneToMany(mappedBy = "certificate")
    private List<PendingCertificateOperationEntity> pendingOperations = new ArrayList<>();

    protected CertificateEntity() {
    }

    public CertificateEntity(String serial, String deviceId, String requestId, String status, String previousStatus,
                             Instant issuedAt, Instant expiresAt, String lastOperation, Instant lastOperationAt,
                             String kmsKeyId, String certificatePem) {
        this.serial = serial;
        this.deviceId = deviceId;
        this.requestId = requestId;
        this.status = status;
        this.previousStatus = previousStatus;
        this.issuedAt = issuedAt;
        this.expiresAt = expiresAt;
        this.lastOperation = lastOperation;
        this.lastOperationAt = lastOperationAt;
        this.kmsKeyId = kmsKeyId;
        this.certificatePem = certificatePem;
    }

    public String getSerial() { return serial; }
    public String getDeviceId() { return deviceId; }
    public String getRequestId() { return requestId; }
    public EnrollmentRequestEntity getRequest() { return request; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getPreviousStatus() { return previousStatus; }
    public void setPreviousStatus(String previousStatus) { this.previousStatus = previousStatus; }
    public Instant getIssuedAt() { return issuedAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public String getLastOperation() { return lastOperation; }
    public void setLastOperation(String lastOperation) { this.lastOperation = lastOperation; }
    public Instant getLastOperationAt() { return lastOperationAt; }
    public void setLastOperationAt(Instant lastOperationAt) { this.lastOperationAt = lastOperationAt; }
    public String getKmsKeyId() { return kmsKeyId; }
    public com.example.demo.kms.KmsKeyEntity getKmsKey() { return kmsKey; }
    public String getCertificatePem() { return certificatePem; }
    public List<EnrollmentRequestEntity> getLinkedRequests() { return linkedRequests; }
    public List<PendingCertificateOperationEntity> getPendingOperations() { return pendingOperations; }
}
