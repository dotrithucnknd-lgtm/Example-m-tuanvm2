package com.cereal_management.dto;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ExportManagementSummaryDTO {

    private Map<String, Long> statusCounts = new LinkedHashMap<>();
    private List<ExportBlockedQueueItemDTO> blockedQueue = new ArrayList<>();
    private List<ExportAssigneeWorkloadDTO> workloadByAssignee = new ArrayList<>();
    private List<ExportOrderDTO> createdOrders = new ArrayList<>();
    private List<ExportOrderDTO> processingOrders = new ArrayList<>();
    private List<ExportOrderDTO> completedOrders = new ArrayList<>();
    private List<ExportOrderDTO> todayOrders = new ArrayList<>();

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

    public List<ExportOrderDTO> getCreatedOrders() {
        return createdOrders;
    }

    public void setCreatedOrders(List<ExportOrderDTO> createdOrders) {
        this.createdOrders = createdOrders;
    }

    public List<ExportOrderDTO> getProcessingOrders() {
        return processingOrders;
    }

    public void setProcessingOrders(List<ExportOrderDTO> processingOrders) {
        this.processingOrders = processingOrders;
    }

    public List<ExportOrderDTO> getCompletedOrders() {
        return completedOrders;
    }

    public void setCompletedOrders(List<ExportOrderDTO> completedOrders) {
        this.completedOrders = completedOrders;
    }

    public List<ExportOrderDTO> getTodayOrders() {
        return todayOrders;
    }

    public void setTodayOrders(List<ExportOrderDTO> todayOrders) {
        this.todayOrders = todayOrders;
    }
}

