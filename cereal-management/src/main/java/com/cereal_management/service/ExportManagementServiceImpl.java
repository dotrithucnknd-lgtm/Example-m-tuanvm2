package com.cereal_management.service;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cereal_management.dto.ExportManagementSummaryDTO;
import com.cereal_management.dto.ExportWorkflowResponse;
import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportOrderItem;
import com.cereal_management.model.ExportStatus;
import com.cereal_management.repository.ExportOrderItemRepository;
import com.cereal_management.repository.ExportOrderRepository;
import com.cereal_management.repository.WarehouseRepository;
import com.cereal_management.service.InventoryReservationService;

@Service
public class ExportManagementServiceImpl implements ExportManagementService {

    private final ExportOrderRepository exportOrderRepository;
    private final ExportOrderItemRepository exportOrderItemRepository;
    private final WarehouseRepository warehouseRepository;
    private final InventoryReservationService inventoryReservationService;

    public ExportManagementServiceImpl(
            ExportOrderRepository exportOrderRepository,
            ExportOrderItemRepository exportOrderItemRepository,
            WarehouseRepository warehouseRepository,
            InventoryReservationService inventoryReservationService
    ) {
        this.exportOrderRepository = exportOrderRepository;
        this.exportOrderItemRepository = exportOrderItemRepository;
        this.warehouseRepository = warehouseRepository;
        this.inventoryReservationService = inventoryReservationService;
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

        summary.setBlockedQueue(List.of());
        summary.setWorkloadByAssignee(List.of());
        return summary;
    }

    @Override
    @Transactional
    public ExportWorkflowResponse runManagementWorkflow(Long exportOrderId, Long assigneeUserId, Integer slaHours) {
        ExportOrder order = findOrder(exportOrderId);
        if (order.getStatus() != ExportStatus.DRAFT
                && order.getStatus() != ExportStatus.PENDING_APPROVAL
                && order.getStatus() != ExportStatus.APPROVED) {
            throw new IllegalStateException("Workflow quản lý chỉ hỗ trợ đơn ở trạng thái Bản nháp/Chờ duyệt/Đã duyệt.");
        }

        List<ExportOrderItem> items = exportOrderItemRepository.findByExportOrderId(order.getId());
        if (items.isEmpty()) {
            throw new IllegalStateException("Đơn xuất chưa có dòng hàng.");
        }

        Long warehouseId = resolveWarehouseId(order);
        inventoryReservationService.reserveForOrder(order, items, warehouseId);

        transition(order, ExportStatus.READY_TO_SHIP);

        ExportWorkflowResponse response = new ExportWorkflowResponse();
        response.setExportOrderId(order.getId());
        response.setStatus(order.getStatus());
        response.setExecutedChecks(List.of("READY_TO_SHIP"));
        response.setSkippedChecks(List.of());
        return response;
    }

    @Override
    @Transactional
    public ExportWorkflowResponse markShipped(Long exportOrderId) {
        ExportOrder order = findOrder(exportOrderId);
        if (order.getStatus() != ExportStatus.READY_TO_SHIP) {
            throw new IllegalStateException("Chỉ đơn Chờ xuất kho mới có thể chuyển sang Đang xuất.");
        }
        transition(order, ExportStatus.IN_TRANSIT);

        ExportWorkflowResponse response = new ExportWorkflowResponse();
        response.setExportOrderId(order.getId());
        response.setStatus(order.getStatus());
        response.setExecutedChecks(List.of("IN_TRANSIT"));
        response.setSkippedChecks(List.of());
        return response;
    }

    private ExportOrder findOrder(Long exportOrderId) {
        return exportOrderRepository.findById(exportOrderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn xuất: " + exportOrderId));
    }

    private Long resolveWarehouseId(ExportOrder order) {
        if (order == null) {
            throw new IllegalStateException("Không tìm thấy đơn xuất.");
        }
        if (order.getWarehouseId() != null) {
            return order.getWarehouseId();
        }
        return warehouseRepository.findByWarehouseName(order.getWarehouseName())
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy kho tương ứng với đơn xuất."))
                .getWarehouseId();
    }

    private void transition(ExportOrder order, ExportStatus toStatus) {
        order.setStatus(toStatus);
        exportOrderRepository.save(order);
    }
}
