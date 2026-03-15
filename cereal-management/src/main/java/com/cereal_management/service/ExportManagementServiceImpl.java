package com.cereal_management.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cereal_management.dto.ExportComplianceIssueDTO;
import com.cereal_management.dto.ExportAssigneeWorkloadDTO;
import com.cereal_management.dto.ExportBlockedQueueItemDTO;
import com.cereal_management.dto.ExportManagementSummaryDTO;
import com.cereal_management.dto.ExportWorkflowResponse;
import com.cereal_management.model.ExportComplianceIssue;
import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportOrderItem;
import com.cereal_management.model.ExportStatus;
import com.cereal_management.repository.ExportComplianceIssueRepository;
import com.cereal_management.repository.ExportOrderItemRepository;
import com.cereal_management.repository.ExportOrderRepository;
import com.cereal_management.repository.UserRepository;

@Service
public class ExportManagementServiceImpl implements ExportManagementService {

    private final ExportOrderRepository exportOrderRepository;
    private final ExportOrderItemRepository exportOrderItemRepository;
    private final ExportComplianceIssueRepository exportComplianceIssueRepository;
    private final ExportRuleEngineService exportRuleEngineService;
    private final UserRepository userRepository;

    public ExportManagementServiceImpl(
            ExportOrderRepository exportOrderRepository,
            ExportOrderItemRepository exportOrderItemRepository,
            ExportComplianceIssueRepository exportComplianceIssueRepository,
            ExportRuleEngineService exportRuleEngineService,
            UserRepository userRepository
    ) {
        this.exportOrderRepository = exportOrderRepository;
        this.exportOrderItemRepository = exportOrderItemRepository;
        this.exportComplianceIssueRepository = exportComplianceIssueRepository;
        this.exportRuleEngineService = exportRuleEngineService;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public ExportManagementSummaryDTO getManagementSummary() {
        ExportManagementSummaryDTO summary = new ExportManagementSummaryDTO();

        Map<ExportStatus, Long> rawStatusCounts = exportOrderRepository.findAll().stream()
                .collect(Collectors.groupingBy(ExportOrder::getStatus, () -> new EnumMap<>(ExportStatus.class), Collectors.counting()));
        for (ExportStatus status : ExportStatus.values()) {
            summary.getStatusCounts().put(status.name(), rawStatusCounts.getOrDefault(status, 0L));
        }

        List<ExportComplianceIssue> openIssues = exportComplianceIssueRepository.findByStatusOrderBySlaDueAtAsc("OPEN");
        Map<Long, ExportOrder> orderById = exportOrderRepository.findAllById(
                openIssues.stream().map(ExportComplianceIssue::getExportOrderId).distinct().toList()
        ).stream().collect(Collectors.toMap(ExportOrder::getId, Function.identity()));

        summary.setBlockedQueue(openIssues.stream()
                .filter(issue -> {
                    ExportOrder order = orderById.get(issue.getExportOrderId());
                    return order != null && order.getStatus() == ExportStatus.BLOCKED;
                })
                .map(issue -> {
                    ExportOrder order = orderById.get(issue.getExportOrderId());
                    ExportBlockedQueueItemDTO dto = new ExportBlockedQueueItemDTO();
                    dto.setExportOrderId(issue.getExportOrderId());
                    dto.setExportCode(order == null ? "N/A" : order.getExportCode());
                    dto.setReasonCode(issue.getReasonCode());
                    dto.setAssigneeUserId(issue.getAssigneeUserId());
                    dto.setAssigneeUsername(userRepository.findById(issue.getAssigneeUserId())
                            .map(user -> user.getUsername())
                            .orElse("unknown"));
                    dto.setSlaDueAt(issue.getSlaDueAt());
                    return dto;
                })
                .toList());

        Map<Long, Long> openIssueByAssignee = openIssues.stream()
                .collect(Collectors.groupingBy(ExportComplianceIssue::getAssigneeUserId, Collectors.counting()));

        summary.setWorkloadByAssignee(openIssueByAssignee.entrySet().stream()
                .map(entry -> {
                    ExportAssigneeWorkloadDTO dto = new ExportAssigneeWorkloadDTO();
                    dto.setAssigneeUserId(entry.getKey());
                    dto.setOpenIssueCount(entry.getValue());
                    dto.setAssigneeUsername(userRepository.findById(entry.getKey())
                            .map(user -> user.getUsername())
                            .orElse("unknown"));
                    return dto;
                })
                .sorted((a, b) -> Long.compare(b.getOpenIssueCount(), a.getOpenIssueCount()))
                .toList());

        return summary;
    }

    @Override
    @Transactional
    public ExportWorkflowResponse runManagementWorkflow(Long exportOrderId, Long assigneeUserId, Integer slaHours) {
        ExportOrder order = findOrder(exportOrderId);
        if (order.getStatus() != ExportStatus.DRAFT) {
            throw new IllegalStateException("Management workflow can start only from DRAFT.");
        }

        validateAutoBlockInputs(assigneeUserId, slaHours);
        List<ExportOrderItem> items = exportOrderItemRepository.findByExportOrderId(order.getId());
        if (items.isEmpty()) {
            throw new IllegalStateException("Export order has no items.");
        }

        ExportWorkflowResponse response = new ExportWorkflowResponse();
        response.setExportOrderId(order.getId());
        List<String> executed = new ArrayList<>();
        List<String> skipped = new ArrayList<>();

        transition(order, ExportStatus.SCREENING);
        ExportCheckPlan plan = exportRuleEngineService.buildPlan(order, items);

        if (plan.isSanctionsEnabled()) {
            executed.add("SANCTIONS");
            if (exportRuleEngineService.sanctionsFailed(order)) {
                response.setBlockingIssue(blockOrder(
                        order,
                        "SANCTIONS",
                        "SANCTIONS_FAILED",
                        "Sanctions screening failed for partner/country.",
                        assigneeUserId,
                        slaHours
                ));
                response.setStatus(order.getStatus());
                response.setExecutedChecks(executed);
                response.setSkippedChecks(skipped);
                return response;
            }
        } else {
            skipped.add("SANCTIONS");
        }

        if (plan.isLicenseEnabled()) {
            transition(order, ExportStatus.LICENSE_CHECK);
            executed.add("LICENSE");
            if (exportRuleEngineService.licenseFailed(order, items)) {
                response.setBlockingIssue(blockOrder(
                        order,
                        "LICENSE",
                        "LICENSE_FAILED",
                        "License check failed because HS/ECCN data is incomplete.",
                        assigneeUserId,
                        slaHours
                ));
                response.setStatus(order.getStatus());
                response.setExecutedChecks(executed);
                response.setSkippedChecks(skipped);
                return response;
            }
        } else {
            skipped.add("LICENSE");
        }

        if (plan.isCustomsEnabled()) {
            transition(order, ExportStatus.CUSTOMS_FILING);
            executed.add("CUSTOMS_FILING");
        } else {
            skipped.add("CUSTOMS_FILING");
        }

        transition(order, ExportStatus.APPROVED);

        response.setStatus(order.getStatus());
        response.setExecutedChecks(executed);
        response.setSkippedChecks(skipped);
        return response;
    }

    @Override
    @Transactional
    public ExportWorkflowResponse markShipped(Long exportOrderId) {
        ExportOrder order = findOrder(exportOrderId);
        if (order.getStatus() != ExportStatus.APPROVED) {
            throw new IllegalStateException("Only APPROVED orders can move to SHIPPED.");
        }
        transition(order, ExportStatus.SHIPPED);

        ExportWorkflowResponse response = new ExportWorkflowResponse();
        response.setExportOrderId(order.getId());
        response.setStatus(order.getStatus());
        response.setExecutedChecks(List.of("SHIPMENT"));
        response.setSkippedChecks(List.of());
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExportComplianceIssueDTO> getComplianceIssues(Long exportOrderId) {
        findOrder(exportOrderId);
        return exportComplianceIssueRepository.findByExportOrderIdOrderByCreatedAtDesc(exportOrderId).stream()
                .map(this::toIssueDto)
                .toList();
    }

    private ExportOrder findOrder(Long exportOrderId) {
        return exportOrderRepository.findById(exportOrderId)
                .orElseThrow(() -> new IllegalArgumentException("Export order not found: " + exportOrderId));
    }

    private void validateAutoBlockInputs(Long assigneeUserId, Integer slaHours) {
        if (assigneeUserId == null) {
            throw new IllegalArgumentException("assigneeUserId is required for auto block.");
        }
        if (slaHours == null || slaHours <= 0) {
            throw new IllegalArgumentException("slaHours must be greater than 0.");
        }
        userRepository.findById(assigneeUserId)
                .orElseThrow(() -> new IllegalArgumentException("Assignee user not found: " + assigneeUserId));
    }

    private void transition(ExportOrder order, ExportStatus toStatus) {
        order.setStatus(toStatus);
        exportOrderRepository.save(order);
    }

    private ExportComplianceIssueDTO blockOrder(
            ExportOrder order,
            String checkType,
            String reasonCode,
            String reasonMessage,
            Long assigneeUserId,
            Integer slaHours
    ) {
        if (reasonCode == null || reasonCode.isBlank() || reasonMessage == null || reasonMessage.isBlank()) {
            throw new IllegalArgumentException("Auto block must include reason code and reason message.");
        }

        order.setStatus(ExportStatus.BLOCKED);
        order.setAssignedTo(assigneeUserId);
        exportOrderRepository.save(order);

        ExportComplianceIssue issue = new ExportComplianceIssue();
        issue.setExportOrderId(order.getId());
        issue.setCheckType(checkType);
        issue.setReasonCode(reasonCode);
        issue.setReasonMessage(reasonMessage);
        issue.setAssigneeUserId(assigneeUserId);
        issue.setSlaDueAt(LocalDateTime.now().plusHours(slaHours));
        issue.setStatus("OPEN");
        issue.setCreatedAt(LocalDateTime.now());

        ExportComplianceIssue savedIssue = exportComplianceIssueRepository.save(issue);
        return toIssueDto(savedIssue);
    }

    private ExportComplianceIssueDTO toIssueDto(ExportComplianceIssue issue) {
        ExportComplianceIssueDTO dto = new ExportComplianceIssueDTO();
        dto.setId(issue.getId());
        dto.setCheckType(issue.getCheckType());
        dto.setReasonCode(issue.getReasonCode());
        dto.setReasonMessage(issue.getReasonMessage());
        dto.setAssigneeUserId(issue.getAssigneeUserId());
        dto.setSlaDueAt(issue.getSlaDueAt());
        dto.setStatus(issue.getStatus());
        return dto;
    }
}
