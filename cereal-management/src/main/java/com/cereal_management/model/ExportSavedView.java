package com.cereal_management.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "[EXPORT_SAVED_VIEW]")
public class ExportSavedView {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "username", nullable = false, length = 100)
    private String username;

    @Column(name = "role_code", nullable = false, length = 30)
    private String roleCode;

    @Column(name = "view_name", nullable = false, length = 100)
    private String viewName;

    @Column(name = "status_filter", length = 30)
    private String statusFilter;

    @Column(name = "risk_level_filter", length = 20)
    private String riskLevelFilter;

    @Column(name = "country_filter", length = 2)
    private String countryFilter;

    @Column(name = "missing_doc_filter")
    private Boolean missingDocFilter;

    @Column(name = "overdue_sla_filter")
    private Boolean overdueSlaFilter;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRoleCode() {
        return roleCode;
    }

    public void setRoleCode(String roleCode) {
        this.roleCode = roleCode;
    }

    public String getViewName() {
        return viewName;
    }

    public void setViewName(String viewName) {
        this.viewName = viewName;
    }

    public String getStatusFilter() {
        return statusFilter;
    }

    public void setStatusFilter(String statusFilter) {
        this.statusFilter = statusFilter;
    }

    public String getRiskLevelFilter() {
        return riskLevelFilter;
    }

    public void setRiskLevelFilter(String riskLevelFilter) {
        this.riskLevelFilter = riskLevelFilter;
    }

    public String getCountryFilter() {
        return countryFilter;
    }

    public void setCountryFilter(String countryFilter) {
        this.countryFilter = countryFilter;
    }

    public Boolean getMissingDocFilter() {
        return missingDocFilter;
    }

    public void setMissingDocFilter(Boolean missingDocFilter) {
        this.missingDocFilter = missingDocFilter;
    }

    public Boolean getOverdueSlaFilter() {
        return overdueSlaFilter;
    }

    public void setOverdueSlaFilter(Boolean overdueSlaFilter) {
        this.overdueSlaFilter = overdueSlaFilter;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

