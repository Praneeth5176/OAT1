package com.example.demo.shared;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "principals")
public class PrincipalEntity {

    @Id
    @Column(name = "principal_id", nullable = false, length = 64)
    private String principalId;

    @Column(name = "external_ref", nullable = false, length = 255, unique = true)
    private String externalRef;

    @Column(name = "display_name", nullable = false, length = 255)
    private String displayName;

    @Column(name = "principal_type", nullable = false, length = 32)
    private String principalType;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected PrincipalEntity() {
    }

    public PrincipalEntity(String principalId, String externalRef, String displayName, String principalType, Instant createdAt) {
        this.principalId = principalId;
        this.externalRef = externalRef;
        this.displayName = displayName;
        this.principalType = principalType;
        this.createdAt = createdAt;
    }

    public String getPrincipalId() {
        return principalId;
    }

    public String getExternalRef() {
        return externalRef;
    }

    public void setExternalRef(String externalRef) {
        this.externalRef = externalRef;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getPrincipalType() {
        return principalType;
    }

    public void setPrincipalType(String principalType) {
        this.principalType = principalType;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
