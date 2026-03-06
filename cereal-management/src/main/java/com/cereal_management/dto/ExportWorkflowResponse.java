package com.cereal_management.dto;

import java.util.ArrayList;
import java.util.List;

import com.cereal_management.model.ExportStatus;

public class ExportWorkflowResponse {

    private Long exportOrderId;
    private ExportStatus status;
    private List<String> executedChecks = new ArrayList<>();
    private List<String> skippedChecks = new ArrayList<>();
    private ExportComplianceIssueDTO blockingIssue;

    public Long getExportOrderId() {
        return exportOrderId;
    }

    public void setExportOrderId(Long exportOrderId) {
        this.exportOrderId = exportOrderId;
    }

    public ExportStatus getStatus() {
        return status;
    }

    public void setStatus(ExportStatus status) {
        this.status = status;
    }

    public List<String> getExecutedChecks() {
        return executedChecks;
    }

    public void setExecutedChecks(List<String> executedChecks) {
        this.executedChecks = executedChecks;
    }

    public List<String> getSkippedChecks() {
        return skippedChecks;
    }

    public void setSkippedChecks(List<String> skippedChecks) {
        this.skippedChecks = skippedChecks;
    }

    public ExportComplianceIssueDTO getBlockingIssue() {
        return blockingIssue;
    }

    public void setBlockingIssue(ExportComplianceIssueDTO blockingIssue) {
        this.blockingIssue = blockingIssue;
    }
}

