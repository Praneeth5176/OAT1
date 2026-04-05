package com.example.demo.admin;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "admin_audit_events")
public class AdminAuditEventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "event_id", nullable = false)
    private Long id;

    @Column(name = "user_id", nullable = false, length = 255)
    private String userId;

    @Column(name = "admin_user_id", length = 64)
    private String adminUserId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "admin_user_id", referencedColumnName = "user_id", insertable = false, updatable = false)
    private AdminUserEntity adminUser;

    @Column(name = "action", nullable = false, length = 128)
    private String action;

    @Column(name = "event_timestamp", nullable = false)
    private Instant timestamp;

    @Column(name = "actor", nullable = false, length = 64)
    private String actor;

    protected AdminAuditEventEntity() {
    }

    public AdminAuditEventEntity(String userId, String adminUserId, String action, Instant timestamp, String actor) {
        this.userId = userId;
        this.adminUserId = adminUserId;
        this.action = action;
        this.timestamp = timestamp;
        this.actor = actor;
    }

    public Long getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public String getAdminUserId() {
        return adminUserId;
    }

    public AdminUserEntity getAdminUser() {
        return adminUser;
    }

    public String getAction() {
        return action;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public String getActor() {
        return actor;
    }
}
