package com.cereal_management.dto;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ExportManagementSummaryDTO {

    private Map<String, Long> statusCounts = new LinkedHashMap<>();
    private List<ExportBlockedQueueItemDTO> blockedQueue = new ArrayList<>();
    private List<ExportAssigneeWorkloadDTO> workloadByAssignee = new ArrayList<>();

    public Map<String, Long> getStatusCounts() {
        return statusCounts;
    }

    public void setStatusCounts(Map<String, Long> statusCounts) {
        this.statusCounts = statusCounts;
    }

    public List<ExportBlockedQueueItemDTO> getBlockedQueue() {
        return blockedQueue;
    }

    public void setBlockedQueue(List<ExportBlockedQueueItemDTO> blockedQueue) {
        this.blockedQueue = blockedQueue;
    }

    public List<ExportAssigneeWorkloadDTO> getWorkloadByAssignee() {
        return workloadByAssignee;
    }

    public void setWorkloadByAssignee(List<ExportAssigneeWorkloadDTO> workloadByAssignee) {
        this.workloadByAssignee = workloadByAssignee;
    }
}

