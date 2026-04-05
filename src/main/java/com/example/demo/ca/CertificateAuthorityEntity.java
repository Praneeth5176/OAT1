package com.example.demo.ca;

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
@Table(name = "certificate_authorities")
public class CertificateAuthorityEntity {

    @Id
    @Column(name = "ca_id", nullable = false, length = 64)
    private String id;

    @Column(name = "type", nullable = false, length = 32)
    private String type;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "region", nullable = false, length = 64)
    private String region;

    @Column(name = "status", nullable = false, length = 64)
    private String status;

    @Column(name = "chain_status", nullable = false, length = 64)
    private String chainStatus;

    @Column(name = "hsm_key_label", nullable = false, length = 255)
    private String hsmKeyLabel;

    @Column(name = "parent_ca_id", length = 64)
    private String parentCaId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_ca_id", referencedColumnName = "ca_id", insertable = false, updatable = false)
    private CertificateAuthorityEntity parentCa;

    @Column(name = "hierarchy_path", nullable = false, length = 1024)
    private String hierarchyPath;

    @Column(name = "workflow_id", length = 64)
    private String workflowId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workflow_id", referencedColumnName = "workflow_id", insertable = false, updatable = false)
    private com.example.demo.workflow.ApprovalWorkflowEntity workflow;

    @Column(name = "csr_pem", length = 4096)
    private String csrPem;

    @Column(name = "subject_dn_json", nullable = false, length = 2048)
    private String subjectDnJson;

    @Column(name = "last_action", nullable = false, length = 128)
    private String lastAction;

    @Column(name = "last_action_at", nullable = false)
    private Instant lastActionAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "parentCa")
    private List<CertificateAuthorityEntity> childAuthorities = new ArrayList<>();

    protected CertificateAuthorityEntity() {
    }

    public CertificateAuthorityEntity(String id, String type, String name, String region, String status, String chainStatus,
                                      String hsmKeyLabel, String parentCaId, String hierarchyPath, String workflowId,
                                      String csrPem, String subjectDnJson, String lastAction, Instant lastActionAt,
                                      Instant createdAt) {
        this.id = id;
        this.type = type;
        this.name = name;
        this.region = region;
        this.status = status;
        this.chainStatus = chainStatus;
        this.hsmKeyLabel = hsmKeyLabel;
        this.parentCaId = parentCaId;
        this.hierarchyPath = hierarchyPath;
        this.workflowId = workflowId;
        this.csrPem = csrPem;
        this.subjectDnJson = subjectDnJson;
        this.lastAction = lastAction;
        this.lastActionAt = lastActionAt;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getType() { return type; }
    public String getName() { return name; }
    public String getRegion() { return region; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getChainStatus() { return chainStatus; }
    public void setChainStatus(String chainStatus) { this.chainStatus = chainStatus; }
    public String getHsmKeyLabel() { return hsmKeyLabel; }
    public String getParentCaId() { return parentCaId; }
    public CertificateAuthorityEntity getParentCa() { return parentCa; }
    public String getHierarchyPath() { return hierarchyPath; }
    public String getWorkflowId() { return workflowId; }
    public void setWorkflowId(String workflowId) { this.workflowId = workflowId; }
    public com.example.demo.workflow.ApprovalWorkflowEntity getWorkflow() { return workflow; }
    public String getCsrPem() { return csrPem; }
    public void setCsrPem(String csrPem) { this.csrPem = csrPem; }
    public String getSubjectDnJson() { return subjectDnJson; }
    public String getLastAction() { return lastAction; }
    public void setLastAction(String lastAction) { this.lastAction = lastAction; }
    public Instant getLastActionAt() { return lastActionAt; }
    public void setLastActionAt(Instant lastActionAt) { this.lastActionAt = lastActionAt; }
    public Instant getCreatedAt() { return createdAt; }
    public List<CertificateAuthorityEntity> getChildAuthorities() { return childAuthorities; }
}
