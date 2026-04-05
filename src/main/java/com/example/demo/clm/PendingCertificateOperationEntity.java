package com.example.demo.clm;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "pending_certificate_operations")
public class PendingCertificateOperationEntity {

    @Id
    @Column(name = "operation_id", nullable = false, length = 64)
    private String operationId;

    @Column(name = "certificate_serial", nullable = false, length = 128)
    private String certificateSerial;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "certificate_serial", referencedColumnName = "certificate_serial", insertable = false, updatable = false)
    private CertificateEntity certificate;

    @Column(name = "target_state", nullable = false, length = 64)
    private String targetState;

    @Column(name = "reason", nullable = false, length = 1024)
    private String reason;

    @Column(name = "requested_by", nullable = false, length = 255)
    private String requestedBy;

    @Column(name = "requested_by_principal_id", length = 64)
    private String requestedByPrincipalId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requested_by_principal_id", referencedColumnName = "principal_id", insertable = false, updatable = false)
    private com.example.demo.shared.PrincipalEntity requestedByPrincipal;

    @Column(name = "comment", length = 1024)
    private String comment;

    @Column(name = "replacement_serial", length = 128)
    private String replacementSerial;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "replacement_serial", referencedColumnName = "certificate_serial", insertable = false, updatable = false)
    private CertificateEntity replacementCertificate;

    @Column(name = "replacement_kms_key_id", length = 128)
    private String replacementKmsKeyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "replacement_kms_key_id", referencedColumnName = "key_id", insertable = false, updatable = false)
    private com.example.demo.kms.KmsKeyEntity replacementKmsKey;

    @Column(name = "replacement_certificate_pem", length = 8192)
    private String replacementCertificatePem;

    protected PendingCertificateOperationEntity() {
    }

    public PendingCertificateOperationEntity(String operationId, String certificateSerial, String targetState, String reason,
                                             String requestedBy, String requestedByPrincipalId, String comment, String replacementSerial,
                                             String replacementKmsKeyId, String replacementCertificatePem) {
        this.operationId = operationId;
        this.certificateSerial = certificateSerial;
        this.targetState = targetState;
        this.reason = reason;
        this.requestedBy = requestedBy;
        this.requestedByPrincipalId = requestedByPrincipalId;
        this.comment = comment;
        this.replacementSerial = replacementSerial;
        this.replacementKmsKeyId = replacementKmsKeyId;
        this.replacementCertificatePem = replacementCertificatePem;
    }

    public String getOperationId() { return operationId; }
    public String getCertificateSerial() { return certificateSerial; }
    public CertificateEntity getCertificate() { return certificate; }
    public String getTargetState() { return targetState; }
    public String getReason() { return reason; }
    public String getRequestedBy() { return requestedBy; }
    public String getRequestedByPrincipalId() { return requestedByPrincipalId; }
    public String getComment() { return comment; }
    public String getReplacementSerial() { return replacementSerial; }
    public CertificateEntity getReplacementCertificate() { return replacementCertificate; }
    public String getReplacementKmsKeyId() { return replacementKmsKeyId; }
    public com.example.demo.kms.KmsKeyEntity getReplacementKmsKey() { return replacementKmsKey; }
    public String getReplacementCertificatePem() { return replacementCertificatePem; }
}
