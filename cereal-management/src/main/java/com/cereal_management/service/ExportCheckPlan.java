package com.cereal_management.service;

public class ExportCheckPlan {

    private final boolean sanctionsEnabled;
    private final boolean licenseEnabled;
    private final boolean customsEnabled;

    public ExportCheckPlan(boolean sanctionsEnabled, boolean licenseEnabled, boolean customsEnabled) {
        this.sanctionsEnabled = sanctionsEnabled;
        this.licenseEnabled = licenseEnabled;
        this.customsEnabled = customsEnabled;
    }

    public boolean isSanctionsEnabled() {
        return sanctionsEnabled;
    }

    public boolean isLicenseEnabled() {
        return licenseEnabled;
    }

    public boolean isCustomsEnabled() {
        return customsEnabled;
    }
}

