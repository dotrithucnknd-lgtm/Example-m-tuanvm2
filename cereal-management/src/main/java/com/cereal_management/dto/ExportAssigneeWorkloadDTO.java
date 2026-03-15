package com.cereal_management.dto;

public class ExportAssigneeWorkloadDTO {

    private Long assigneeUserId;
    private String assigneeUsername;
    private long openIssueCount;

    public Long getAssigneeUserId() {
        return assigneeUserId;
    }

    public void setAssigneeUserId(Long assigneeUserId) {
        this.assigneeUserId = assigneeUserId;
    }

    public String getAssigneeUsername() {
        return assigneeUsername;
    }

    public void setAssigneeUsername(String assigneeUsername) {
        this.assigneeUsername = assigneeUsername;
    }

    public long getOpenIssueCount() {
        return openIssueCount;
    }

    public void setOpenIssueCount(long openIssueCount) {
        this.openIssueCount = openIssueCount;
    }
}

