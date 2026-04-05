package com.example.demo.ca;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "certificate_profiles")
public class CertificateProfileEntity {

    @Id
    @Column(name = "profile_id", nullable = false, length = 64)
    private String id;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "usage", nullable = false, length = 32)
    private String usage;

    @Column(name = "key_algorithm", nullable = false, length = 64)
    private String keyAlgorithm;

    @Column(name = "validity_days", nullable = false)
    private int validityDays;

    @Column(name = "version", nullable = false)
    private int version;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "eku_json", nullable = false, length = 2048)
    private String ekuJson;

    @Column(name = "extensions_json", nullable = false, length = 4096)
    private String extensionsJson;

    protected CertificateProfileEntity() {
    }

    public CertificateProfileEntity(String id, String name, String usage, String keyAlgorithm, int validityDays,
                                    int version, String status, Instant createdAt, Instant updatedAt,
                                    String ekuJson, String extensionsJson) {
        this.id = id;
        this.name = name;
        this.usage = usage;
        this.keyAlgorithm = keyAlgorithm;
        this.validityDays = validityDays;
        this.version = version;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.ekuJson = ekuJson;
        this.extensionsJson = extensionsJson;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getUsage() { return usage; }
    public String getKeyAlgorithm() { return keyAlgorithm; }
    public int getValidityDays() { return validityDays; }
    public int getVersion() { return version; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public String getEkuJson() { return ekuJson; }
    public String getExtensionsJson() { return extensionsJson; }
}
