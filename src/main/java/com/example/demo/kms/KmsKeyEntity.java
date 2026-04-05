package com.example.demo.kms;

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
@Table(name = "kms_keys")
public class KmsKeyEntity {

    @Id
    @Column(name = "key_id", nullable = false, length = 64)
    private String keyId;

    @Column(name = "alias", nullable = false, length = 255)
    private String alias;

    @Column(name = "tenant", nullable = false, length = 255)
    private String tenant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant", referencedColumnName = "tenant_id", insertable = false, updatable = false)
    private com.example.demo.admin.TenantEntity tenantRef;

    @Column(name = "owner_app", nullable = false, length = 255)
    private String ownerApp;

    @Column(name = "environment", nullable = false, length = 64)
    private String environment;

    @Column(name = "region", nullable = false, length = 64)
    private String region;

    @Column(name = "algorithm", nullable = false, length = 64)
    private String algorithm;

    @Column(name = "key_size")
    private Integer keySize;

    @Column(name = "curve_name", length = 32)
    private String curveName;

    @Column(name = "purpose", nullable = false, length = 64)
    private String purpose;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "exportable", nullable = false)
    private boolean exportable;

    @Column(name = "protection", nullable = false, length = 64)
    private String protection;

    @Column(name = "hsm_backed", nullable = false)
    private boolean hsmBacked;

    @Column(name = "hsm_key_id", nullable = false, length = 128)
    private String hsmKeyId;

    @Column(name = "policy_id", length = 64)
    private String policyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "policy_id", referencedColumnName = "policy_id", insertable = false, updatable = false)
    private KmsPolicyEntity policy;

    @Column(name = "workflow_id", length = 64)
    private String workflowId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workflow_id", referencedColumnName = "workflow_id", insertable = false, updatable = false)
    private com.example.demo.workflow.ApprovalWorkflowEntity workflow;

    @Column(name = "last_used_at")
    private Instant lastUsedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "rotation_due_at")
    private Instant rotationDueAt;

    @Column(name = "deletion_scheduled_at")
    private Instant deletionScheduledAt;

    @Column(name = "last_operation", nullable = false, length = 128)
    private String lastOperation;

    @Column(name = "tags_json", nullable = false, length = 4096)
    private String tagsJson;

    @OneToMany(mappedBy = "kmsKey")
    private List<com.example.demo.clm.EnrollmentRequestEntity> enrollmentRequests = new ArrayList<>();

    @OneToMany(mappedBy = "kmsKey")
    private List<com.example.demo.clm.CertificateEntity> certificates = new ArrayList<>();

    @OneToMany(mappedBy = "key")
    private List<KmsCryptoOperationEntity> cryptoOperations = new ArrayList<>();

    protected KmsKeyEntity() {
    }

    public KmsKeyEntity(String keyId, String alias, String tenant, String ownerApp, String environment, String region,
                        String algorithm, Integer keySize, String curveName, String purpose, int version, String status,
                        boolean exportable, String protection, boolean hsmBacked, String hsmKeyId, String policyId,
                        String workflowId, Instant lastUsedAt, Instant createdAt, Instant updatedAt, Instant rotationDueAt,
                        Instant deletionScheduledAt, String lastOperation, String tagsJson) {
        this.keyId = keyId;
        this.alias = alias;
        this.tenant = tenant;
        this.ownerApp = ownerApp;
        this.environment = environment;
        this.region = region;
        this.algorithm = algorithm;
        this.keySize = keySize;
        this.curveName = curveName;
        this.purpose = purpose;
        this.version = version;
        this.status = status;
        this.exportable = exportable;
        this.protection = protection;
        this.hsmBacked = hsmBacked;
        this.hsmKeyId = hsmKeyId;
        this.policyId = policyId;
        this.workflowId = workflowId;
        this.lastUsedAt = lastUsedAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.rotationDueAt = rotationDueAt;
        this.deletionScheduledAt = deletionScheduledAt;
        this.lastOperation = lastOperation;
        this.tagsJson = tagsJson;
    }

    public String getKeyId() { return keyId; }
    public String getAlias() { return alias; }
    public String getTenant() { return tenant; }
    public com.example.demo.admin.TenantEntity getTenantRef() { return tenantRef; }
    public String getOwnerApp() { return ownerApp; }
    public String getEnvironment() { return environment; }
    public String getRegion() { return region; }
    public String getAlgorithm() { return algorithm; }
    public Integer getKeySize() { return keySize; }
    public String getCurveName() { return curveName; }
    public String getPurpose() { return purpose; }
    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isExportable() { return exportable; }
    public String getProtection() { return protection; }
    public boolean isHsmBacked() { return hsmBacked; }
    public String getHsmKeyId() { return hsmKeyId; }
    public String getPolicyId() { return policyId; }
    public void setPolicyId(String policyId) { this.policyId = policyId; }
    public KmsPolicyEntity getPolicy() { return policy; }
    public String getWorkflowId() { return workflowId; }
    public void setWorkflowId(String workflowId) { this.workflowId = workflowId; }
    public com.example.demo.workflow.ApprovalWorkflowEntity getWorkflow() { return workflow; }
    public Instant getLastUsedAt() { return lastUsedAt; }
    public void setLastUsedAt(Instant lastUsedAt) { this.lastUsedAt = lastUsedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public Instant getRotationDueAt() { return rotationDueAt; }
    public void setRotationDueAt(Instant rotationDueAt) { this.rotationDueAt = rotationDueAt; }
    public Instant getDeletionScheduledAt() { return deletionScheduledAt; }
    public void setDeletionScheduledAt(Instant deletionScheduledAt) { this.deletionScheduledAt = deletionScheduledAt; }
    public String getLastOperation() { return lastOperation; }
    public void setLastOperation(String lastOperation) { this.lastOperation = lastOperation; }
    public String getTagsJson() { return tagsJson; }
    public List<com.example.demo.clm.EnrollmentRequestEntity> getEnrollmentRequests() { return enrollmentRequests; }
    public List<com.example.demo.clm.CertificateEntity> getCertificates() { return certificates; }
    public List<KmsCryptoOperationEntity> getCryptoOperations() { return cryptoOperations; }
}
