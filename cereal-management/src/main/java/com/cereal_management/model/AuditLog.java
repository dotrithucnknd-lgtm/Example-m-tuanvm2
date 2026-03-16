package com.cereal_management.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "audit_log")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "audit_id")
    private Long auditId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "action", length = 50)
    private String action;

    @Column(name = "entity_name", length = 100)
    private String entityName;

    @Column(name = "entity_id")
    private Long entityId;

    @Column(name = "old_value", columnDefinition = "NVARCHAR(MAX)")
    private String oldValue;

    @Column(name = "new_value", columnDefinition = "NVARCHAR(MAX)")
    private String newValue;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "warning_ignored")
    private Boolean warningIgnored;

    @Column(name = "warning_ignored_by")
    private Long warningIgnoredBy;

    @Column(name = "warning_ignored_at")
    private LocalDateTime warningIgnoredAt;

    protected AuditLog() {
    }

    public AuditLog(
            Long userId,
            String action,
            String entityName,
            Long entityId,
            String oldValue,
            String newValue,
            String ipAddress
    ) {
        this.userId = userId;
        this.action = action;
        this.entityName = entityName;
        this.entityId = entityId;
        this.oldValue = oldValue;
        this.newValue = newValue;
        this.ipAddress = ipAddress;
        this.createdAt = LocalDateTime.now();
        this.warningIgnored = Boolean.FALSE;
    }

    public Long getAuditId() {
        return auditId;
    }

    public void setAuditId(Long auditId) {
        this.auditId = auditId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getEntityName() {
        return entityName;
    }

    public void setEntityName(String entityName) {
        this.entityName = entityName;
    }

    public Long getEntityId() {
        return entityId;
    }

    public void setEntityId(Long entityId) {
        this.entityId = entityId;
    }

    public String getOldValue() {
        return oldValue;
    }

    public void setOldValue(String oldValue) {
        this.oldValue = oldValue;
    }

    public String getNewValue() {
        return newValue;
    }

    public void setNewValue(String newValue) {
        this.newValue = newValue;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Boolean getWarningIgnored() {
        return warningIgnored;
    }

    public void setWarningIgnored(Boolean warningIgnored) {
        this.warningIgnored = warningIgnored;
    }

    public Long getWarningIgnoredBy() {
        return warningIgnoredBy;
    }

    public void setWarningIgnoredBy(Long warningIgnoredBy) {
        this.warningIgnoredBy = warningIgnoredBy;
    }

    public LocalDateTime getWarningIgnoredAt() {
        return warningIgnoredAt;
    }

    public void setWarningIgnoredAt(LocalDateTime warningIgnoredAt) {
        this.warningIgnoredAt = warningIgnoredAt;
    }
}
