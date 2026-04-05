package com.example.demo.kms;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "kms_crypto_operations")
public class KmsCryptoOperationEntity {

    @Id
    @Column(name = "operation_id", nullable = false, length = 64)
    private String operationId;

    @Column(name = "key_id", nullable = false, length = 64)
    private String keyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "key_id", referencedColumnName = "key_id", insertable = false, updatable = false)
    private KmsKeyEntity key;

    @Column(name = "alias", nullable = false, length = 255)
    private String alias;

    @Column(name = "operation", nullable = false, length = 32)
    private String operation;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "requester", nullable = false, length = 255)
    private String requester;

    @Column(name = "requester_principal_id", length = 64)
    private String requesterPrincipalId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requester_principal_id", referencedColumnName = "principal_id", insertable = false, updatable = false)
    private com.example.demo.shared.PrincipalEntity requesterPrincipal;

    @Column(name = "client_app", nullable = false, length = 255)
    private String clientApp;

    @Column(name = "policy_decision", nullable = false, length = 255)
    private String policyDecision;

    @Column(name = "result_summary", nullable = false, length = 1024)
    private String resultSummary;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected KmsCryptoOperationEntity() {
    }

    public KmsCryptoOperationEntity(String operationId, String keyId, String alias, String operation, String status,
                                    String requester, String requesterPrincipalId, String clientApp, String policyDecision, String resultSummary,
                                    Instant createdAt) {
        this.operationId = operationId;
        this.keyId = keyId;
        this.alias = alias;
        this.operation = operation;
        this.status = status;
        this.requester = requester;
        this.requesterPrincipalId = requesterPrincipalId;
        this.clientApp = clientApp;
        this.policyDecision = policyDecision;
        this.resultSummary = resultSummary;
        this.createdAt = createdAt;
    }

    public String getOperationId() { return operationId; }
    public String getKeyId() { return keyId; }
    public KmsKeyEntity getKey() { return key; }
    public String getAlias() { return alias; }
    public String getOperation() { return operation; }
    public String getStatus() { return status; }
    public String getRequester() { return requester; }
    public String getRequesterPrincipalId() { return requesterPrincipalId; }
    public String getClientApp() { return clientApp; }
    public String getPolicyDecision() { return policyDecision; }
    public String getResultSummary() { return resultSummary; }
    public Instant getCreatedAt() { return createdAt; }
}
