package com.example.demo.admin;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tenants")
public class TenantEntity {

    @Id
    @Column(name = "tenant_id", nullable = false, length = 64)
    private String id;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "tenant")
    private List<AdminUserEntity> users = new ArrayList<>();

    @OneToMany(mappedBy = "tenantRef")
    private List<com.example.demo.kms.KmsKeyEntity> kmsKeys = new ArrayList<>();

    @OneToMany(mappedBy = "tenantRef")
    private List<com.example.demo.kms.KmsPolicyEntity> kmsPolicies = new ArrayList<>();

    protected TenantEntity() {
    }

    public TenantEntity(String id, String name, String status, Instant createdAt) {
        this.id = id;
        this.name = name;
        this.status = status;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<AdminUserEntity> getUsers() {
        return users;
    }

    public List<com.example.demo.kms.KmsKeyEntity> getKmsKeys() {
        return kmsKeys;
    }

    public List<com.example.demo.kms.KmsPolicyEntity> getKmsPolicies() {
        return kmsPolicies;
    }
}
