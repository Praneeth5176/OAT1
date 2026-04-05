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
@Table(name = "enrollment_requests")
public class EnrollmentRequestEntity {

    @Id
    @Column(name = "request_id", nullable = false, length = 64)
    private String requestId;

    @Column(name = "device_id", nullable = false, length = 255)
    private String deviceId;

    @Column(name = "profile_id", nullable = false, length = 128)
    private String profileId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_id", referencedColumnName = "profile_id", insertable = false, updatable = false)
    private com.example.demo.ca.CertificateProfileEntity profile;

    @Column(name = "requester", nullable = false, length = 255)
    private String requester;

    @Column(name = "requester_principal_id", length = 64)
    private String requesterPrincipalId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requester_principal_id", referencedColumnName = "principal_id", insertable = false, updatable = false)
    private com.example.demo.shared.PrincipalEntity requesterPrincipal;

    @Column(name = "kms_key_id", nullable = false, length = 128)
    private String kmsKeyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "kms_key_id", referencedColumnName = "key_id", insertable = false, updatable = false)
    private com.example.demo.kms.KmsKeyEntity kmsKey;

    @Column(name = "csr_pem", nullable = false, length = 4096)
    private String csrPem;

    @Column(name = "proof_challenge", nullable = false, length = 512)
    private String proofChallenge;

    @Column(name = "proof_signature", nullable = false, length = 1024)
    private String proofSignature;

    @Column(name = "state", nullable = false, length = 64)
    private String state;

    @Column(name = "certificate_serial", length = 128)
    private String certificateSerial;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "certificate_serial", referencedColumnName = "certificate_serial", insertable = false, updatable = false)
    private CertificateEntity certificate;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "workflow_id", length = 64)
    private String workflowId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workflow_id", referencedColumnName = "workflow_id", insertable = false, updatable = false)
    private com.example.demo.workflow.ApprovalWorkflowEntity workflow;

    @OneToMany(mappedBy = "request")
    private List<CertificateEntity> issuedCertificates = new ArrayList<>();

    protected EnrollmentRequestEntity() {
    }

    public EnrollmentRequestEntity(String requestId, String deviceId, String profileId, String requester, String requesterPrincipalId, String kmsKeyId,
                                   String csrPem, String proofChallenge, String proofSignature, String state,
                                   String certificateSerial, Instant createdAt, Instant approvedAt, String workflowId) {
        this.requestId = requestId;
        this.deviceId = deviceId;
        this.profileId = profileId;
        this.requester = requester;
        this.requesterPrincipalId = requesterPrincipalId;
        this.kmsKeyId = kmsKeyId;
        this.csrPem = csrPem;
        this.proofChallenge = proofChallenge;
        this.proofSignature = proofSignature;
        this.state = state;
        this.certificateSerial = certificateSerial;
        this.createdAt = createdAt;
        this.approvedAt = approvedAt;
        this.workflowId = workflowId;
    }

    public String getRequestId() { return requestId; }
    public String getDeviceId() { return deviceId; }
    public String getProfileId() { return profileId; }
    public com.example.demo.ca.CertificateProfileEntity getProfile() { return profile; }
    public String getRequester() { return requester; }
    public String getRequesterPrincipalId() { return requesterPrincipalId; }
    public String getKmsKeyId() { return kmsKeyId; }
    public com.example.demo.kms.KmsKeyEntity getKmsKey() { return kmsKey; }
    public String getCsrPem() { return csrPem; }
    public String getProofChallenge() { return proofChallenge; }
    public String getProofSignature() { return proofSignature; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public String getCertificateSerial() { return certificateSerial; }
    public void setCertificateSerial(String certificateSerial) { this.certificateSerial = certificateSerial; }
    public CertificateEntity getCertificate() { return certificate; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getApprovedAt() { return approvedAt; }
    public void setApprovedAt(Instant approvedAt) { this.approvedAt = approvedAt; }
    public String getWorkflowId() { return workflowId; }
    public void setWorkflowId(String workflowId) { this.workflowId = workflowId; }
    public com.example.demo.workflow.ApprovalWorkflowEntity getWorkflow() { return workflow; }
    public List<CertificateEntity> getIssuedCertificates() { return issuedCertificates; }
}
