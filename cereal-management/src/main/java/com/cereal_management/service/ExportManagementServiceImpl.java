package com.cereal_management.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cereal_management.dto.ExportManagementSummaryDTO;
import com.cereal_management.mapper.ExportOrderMapper;
import com.cereal_management.dto.ExportWorkflowResponse;
import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportStatus;
import com.cereal_management.repository.ExportOrderRepository;

@Service
public class ExportManagementServiceImpl implements ExportManagementService {

    private final ExportOrderRepository exportOrderRepository;
    private final ExportOrderMapper exportOrderMapper;
    private final ExportOrderService exportOrderService;

    public ExportManagementServiceImpl(
            ExportOrderRepository exportOrderRepository,
            ExportOrderMapper exportOrderMapper,
            ExportOrderService exportOrderService
    ) {
        this.exportOrderRepository = exportOrderRepository;
        this.exportOrderMapper = exportOrderMapper;
        this.exportOrderService = exportOrderService;
    }

    @Override
    @Transactional(readOnly = true)
    public ExportManagementSummaryDTO getManagementSummary() {
        ExportManagementSummaryDTO summary = new ExportManagementSummaryDTO();

        Map<ExportStatus, Long> rawStatusCounts = exportOrderRepository.findAll().stream()
                .collect(Collectors.groupingBy(ExportOrder::getStatus, () -> new EnumMap<>(ExportStatus.class), Collectors.counting()));
        long approvedCount = rawStatusCounts.getOrDefault(ExportStatus.APPROVED, 0L)
                + rawStatusCounts.getOrDefault(ExportStatus.READY_TO_SHIP, 0L)
                + rawStatusCounts.getOrDefault(ExportStatus.IN_TRANSIT, 0L);
        summary.getStatusCounts().put(ExportStatus.DRAFT.name(), rawStatusCounts.getOrDefault(ExportStatus.DRAFT, 0L));
        summary.getStatusCounts().put(ExportStatus.PENDING_APPROVAL.name(), rawStatusCounts.getOrDefault(ExportStatus.PENDING_APPROVAL, 0L));
        summary.getStatusCounts().put(ExportStatus.PENDING_IMPORT.name(), rawStatusCounts.getOrDefault(ExportStatus.PENDING_IMPORT, 0L));
        summary.getStatusCounts().put(ExportStatus.APPROVED.name(), approvedCount);
        summary.getStatusCounts().put(ExportStatus.COMPLETED.name(), rawStatusCounts.getOrDefault(ExportStatus.COMPLETED, 0L));
        summary.getStatusCounts().put(ExportStatus.CANCELLED.name(), rawStatusCounts.getOrDefault(ExportStatus.CANCELLED, 0L));

        summary.setCreatedOrders(
                exportOrderRepository.findTop8ByStatusOrderByCreatedDateDesc(ExportStatus.DRAFT).stream()
                        .map(exportOrderMapper::toDto)
                        .toList()
        );

        summary.setProcessingOrders(
                exportOrderRepository.findTop8ByStatusInOrderByCreatedDateDesc(List.of(
                        ExportStatus.PENDING_APPROVAL,
                        ExportStatus.PENDING_IMPORT,
                        ExportStatus.APPROVED,
                        ExportStatus.READY_TO_SHIP,
                        ExportStatus.IN_TRANSIT
                )).stream()
                        .map(exportOrderMapper::toDto)
                        .toList()
        );

        summary.setCompletedOrders(
                exportOrderRepository.findTop8ByStatusOrderByCreatedDateDesc(ExportStatus.COMPLETED).stream()
                        .map(exportOrderMapper::toDto)
                        .toList()
        );

        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime endOfDayExclusive = today.plusDays(1).atStartOfDay();
        summary.setTodayOrders(
                exportOrderRepository.findTop8ByCreatedDateBetweenOrderByCreatedDateDesc(startOfDay, endOfDayExclusive).stream()
                        .map(exportOrderMapper::toDto)
                        .toList()
        );

        summary.setBlockedQueue(List.of());
        summary.setWorkloadByAssignee(List.of());
        return summary;
    }

    @Override
    @Transactional
    public ExportWorkflowResponse runManagementWorkflow(Long exportOrderId, Long assigneeUserId, Integer slaHours) {
        ExportOrder order = findOrder(exportOrderId);
        if (order.getStatus() != ExportStatus.DRAFT
                && order.getStatus() != ExportStatus.PENDING_APPROVAL) {
            throw new IllegalStateException("Workflow quản lý chỉ hỗ trợ đơn ở trạng thái Bản nháp/Chờ duyệt.");
        }

        if (order.getStatus() == ExportStatus.DRAFT) {
            order = exportOrderService.submitForApproval(order.getId(), false);
        } else {
            order = exportOrderService.approveOrder(order.getId());
        }

        ExportWorkflowResponse response = new ExportWorkflowResponse();
        response.setExportOrderId(order.getId());
        response.setStatus(order.getStatus());
        response.setExecutedChecks(List.of(order.getStatus().name()));
        response.setSkippedChecks(List.of());
        return response;
    }

    @Override
    @Transactional
    public ExportWorkflowResponse markShipped(Long exportOrderId) {
        ExportOrder order = findOrder(exportOrderId);
        if (order.getStatus() != ExportStatus.APPROVED) {
            throw new IllegalStateException("Chỉ đơn Chờ xuất kho mới có thể hoàn tất.");
        }
        String completedBy = order.getCreatedBy();
        if (completedBy == null || completedBy.isBlank()) {
            throw new IllegalStateException("Thiếu thông tin người thực hiện để hoàn tất đơn.");
        }
        ExportOrder completed = exportOrderService.completeOrder(order.getId(), completedBy);

        ExportWorkflowResponse response = new ExportWorkflowResponse();
        response.setExportOrderId(completed.getId());
        response.setStatus(completed.getStatus());
        response.setExecutedChecks(List.of("COMPLETED"));
        response.setSkippedChecks(List.of());
        return response;
    }

    private ExportOrder findOrder(Long exportOrderId) {
        return exportOrderRepository.findById(exportOrderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn xuất: " + exportOrderId));
    }

    private void transition(ExportOrder order, ExportStatus toStatus) {
        order.setStatus(toStatus);
        exportOrderRepository.save(order);
    }
}
