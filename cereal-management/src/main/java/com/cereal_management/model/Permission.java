package com.cereal_management.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "[PERMISSION]")
public class Permission {
    @Column(name = "permission_id")
    @Id
    Long permissionId;
    @Column(name = "permission_code")
    String permissionCode;
    @Column(name = "permission_name")
    String permissionName;
    @Column(name = "description")
    String description;

    public Permission() {
    }

    public Permission(Long permissionId, String permissionCode, String permissionName, String description) {
        this.permissionId = permissionId;
        this.permissionCode = permissionCode;
        this.permissionName = permissionName;
        this.description = description;
    }
    public Long getPermissionId() {
        return permissionId;
    }
    public void setPermissionId(Long permissionId) {
        this.permissionId = permissionId;
    }
    public String getPermissionCode() {
        return permissionCode;
    }
    public void setPermissionCode(String permissionCode) {
        this.permissionCode = permissionCode;
    }
    public String getPermissionName() {
        return permissionName;
    }
    public void setPermissionName(String permissionName) {
        this.permissionName = permissionName;
    }
    public String getDescription() {
        return description;
    }
    public void setDescription(String description) {
        this.description = description;
    }
}
