package com.cereal_management.dto;

import java.time.LocalDateTime;

public class ExportDocumentHubItem {

    private String documentType;
    private String version;
    private String status;
    private LocalDateTime updatedAt;
    private String history;

    public ExportDocumentHubItem(String documentType, String version, String status, LocalDateTime updatedAt, String history) {
        this.documentType = documentType;
        this.version = version;
        this.status = status;
        this.updatedAt = updatedAt;
        this.history = history;
    }

    public String getDocumentType() {
        return documentType;
    }

    public String getVersion() {
        return version;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public String getHistory() {
        return history;
    }
}

