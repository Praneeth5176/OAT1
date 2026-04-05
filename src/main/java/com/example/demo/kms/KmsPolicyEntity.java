package com.example.demo.kms;

import jakarta.persistence.Column;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

@Entity
@Table(name = "kms_policies")
public class KmsPolicyEntity {

    @Id
    @Column(name = "policy_id", nullable = false, length = 64)
    private String id;

    @Column(name = "tenant", nullable = false, length = 255)
    private String tenant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant", referencedColumnName = "tenant_id", insertable = false, updatable = false)
    private com.example.demo.admin.TenantEntity tenantRef;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "version_note", nullable = false, length = 512)
    private String versionNote;

    @Column(name = "allowed_algorithms_csv", nullable = false, length = 512)
    private String allowedAlgorithmsCsv;

    @Column(name = "rsa_min_bits", nullable = false)
    private int rsaMinBits;

    @Column(name = "rsa_max_bits", nullable = false)
    private int rsaMaxBits;

    @Column(name = "allowed_curves_csv", nullable = false, length = 512)
    private String allowedCurvesCsv;

    @Column(name = "approval_required_for_csv", nullable = false, length = 512)
    private String approvalRequiredForCsv;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "activated_at")
    private Instant activatedAt;

    @Column(name = "rules_json", nullable = false, length = 8192)
    private String rulesJson;

    @Column(name = "rate_limits_json", nullable = false, length = 4096)
    private String rateLimitsJson;

    @Column(name = "allowed_roles_csv", nullable = false, length = 512)
    private String allowedRolesCsv;

    @Column(name = "environment", nullable = false, length = 64)
    private String environment;

    @Column(name = "owner_app", nullable = false, length = 255)
    private String ownerApp;

    @OneToMany(mappedBy = "policy")
    private List<KmsKeyEntity> keys = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "kms_policy_allowed_algorithms", joinColumns = @JoinColumn(name = "policy_id"))
    @Column(name = "algorithm", nullable = false, length = 128)
    private List<String> allowedAlgorithms = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "kms_policy_allowed_curves", joinColumns = @JoinColumn(name = "policy_id"))
    @Column(name = "curve_name", nullable = false, length = 128)
    private List<String> allowedCurves = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "kms_policy_approval_requirements", joinColumns = @JoinColumn(name = "policy_id"))
    @Column(name = "operation_name", nullable = false, length = 128)
    private List<String> approvalRequiredFor = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "kms_policy_allowed_roles", joinColumns = @JoinColumn(name = "policy_id"))
    @Column(name = "role_name", nullable = false, length = 128)
    private List<String> allowedRoles = new ArrayList<>();

    protected KmsPolicyEntity() {
    }

    public KmsPolicyEntity(String id, String tenant, int version, String status, String versionNote,
                           List<String> allowedAlgorithms, int rsaMinBits, int rsaMaxBits, List<String> allowedCurves,
                           List<String> approvalRequiredFor, Instant createdAt, Instant activatedAt, String rulesJson,
                           String rateLimitsJson, List<String> allowedRoles, String environment, String ownerApp) {
        this.id = id;
        this.tenant = tenant;
        this.version = version;
        this.status = status;
        this.versionNote = versionNote;
        this.allowedAlgorithms = allowedAlgorithms == null ? new ArrayList<>() : new ArrayList<>(allowedAlgorithms);
        this.allowedAlgorithmsCsv = toCsv(this.allowedAlgorithms);
        this.rsaMinBits = rsaMinBits;
        this.rsaMaxBits = rsaMaxBits;
        this.allowedCurves = allowedCurves == null ? new ArrayList<>() : new ArrayList<>(allowedCurves);
        this.allowedCurvesCsv = toCsv(this.allowedCurves);
        this.approvalRequiredFor = approvalRequiredFor == null ? new ArrayList<>() : new ArrayList<>(approvalRequiredFor);
        this.approvalRequiredForCsv = toCsv(this.approvalRequiredFor);
        this.createdAt = createdAt;
        this.activatedAt = activatedAt;
        this.rulesJson = rulesJson;
        this.rateLimitsJson = rateLimitsJson;
        this.allowedRoles = allowedRoles == null ? new ArrayList<>() : new ArrayList<>(allowedRoles);
        this.allowedRolesCsv = toCsv(this.allowedRoles);
        this.environment = environment;
        this.ownerApp = ownerApp;
    }

    public String getId() { return id; }
    public String getTenant() { return tenant; }
    public com.example.demo.admin.TenantEntity getTenantRef() { return tenantRef; }
    public int getVersion() { return version; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getVersionNote() { return versionNote; }
    public List<String> getAllowedAlgorithms() { return allowedAlgorithms; }
    public int getRsaMinBits() { return rsaMinBits; }
    public int getRsaMaxBits() { return rsaMaxBits; }
    public List<String> getAllowedCurves() { return allowedCurves; }
    public List<String> getApprovalRequiredFor() { return approvalRequiredFor; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getActivatedAt() { return activatedAt; }
    public void setActivatedAt(Instant activatedAt) { this.activatedAt = activatedAt; }
    public String getRulesJson() { return rulesJson; }
    public String getRateLimitsJson() { return rateLimitsJson; }
    public List<String> getAllowedRoles() { return allowedRoles; }
    public String getEnvironment() { return environment; }
    public String getOwnerApp() { return ownerApp; }
    public List<KmsKeyEntity> getKeys() { return keys; }

    @PrePersist
    @PreUpdate
    void syncLegacyCsvColumns() {
        this.allowedAlgorithmsCsv = toCsv(this.allowedAlgorithms);
        this.allowedCurvesCsv = toCsv(this.allowedCurves);
        this.approvalRequiredForCsv = toCsv(this.approvalRequiredFor);
        this.allowedRolesCsv = toCsv(this.allowedRoles);
    }

    private String toCsv(List<String> values) {
        if (values == null || values.isEmpty()) {
            return "";
        }
        StringJoiner joiner = new StringJoiner(",");
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                joiner.add(value);
            }
        }
        return joiner.toString();
    }
}
