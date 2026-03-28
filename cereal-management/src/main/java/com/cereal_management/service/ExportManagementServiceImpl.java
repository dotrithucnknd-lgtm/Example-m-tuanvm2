package com.cereal_management.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Comparator;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cereal_management.dto.ExportHistoryItemDTO;
import com.cereal_management.dto.ExportHistoryPageDTO;
import com.cereal_management.dto.ExportManagementSummaryDTO;
import com.cereal_management.dto.ExportSyncInfoDTO;
import com.cereal_management.dto.ExportWorkflowResponse;
import com.cereal_management.mapper.ExportOrderMapper;
import com.cereal_management.model.AuditLog;
import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportStatus;
import com.cereal_management.repository.AuditLogRepository;
import com.cereal_management.repository.ExportOrderRepository;
import com.cereal_management.repository.UserRepository;

@Service
public class ExportManagementServiceImpl implements ExportManagementService {

    private final ExportOrderRepository exportOrderRepository;
    private final ExportOrderMapper exportOrderMapper;
    private final ExportOrderService exportOrderService;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;

    public ExportManagementServiceImpl(
            ExportOrderRepository exportOrderRepository,
            ExportOrderMapper exportOrderMapper,
            ExportOrderService exportOrderService,
            UserRepository userRepository,
            AuditLogRepository auditLogRepository
    ) {
        this.exportOrderRepository = exportOrderRepository;
        this.exportOrderMapper = exportOrderMapper;
        this.exportOrderService = exportOrderService;
        this.userRepository = userRepository;
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public ExportManagementSummaryDTO getManagementSummary() {
        ExportManagementSummaryDTO summary = new ExportManagementSummaryDTO();
        int pageSize = 10;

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
                exportOrderRepository.findByStatusOrderByCreatedDateDesc(ExportStatus.DRAFT, PageRequest.of(0, pageSize)).stream()
                        .map(exportOrderMapper::toDto)
                        .toList()
        );

        summary.setProcessingOrders(
                exportOrderRepository.findByStatusInOrderByCreatedDateDesc(List.of(
                        ExportStatus.PENDING_APPROVAL,
                        ExportStatus.PENDING_IMPORT,
                        ExportStatus.APPROVED,
                        ExportStatus.READY_TO_SHIP,
                        ExportStatus.IN_TRANSIT
                ), PageRequest.of(0, pageSize)).stream()
                        .map(exportOrderMapper::toDto)
                        .toList()
        );

        summary.setCompletedOrders(
                exportOrderRepository.findByStatusOrderByCreatedDateDesc(ExportStatus.COMPLETED, PageRequest.of(0, pageSize)).stream()
                        .map(exportOrderMapper::toDto)
                        .toList()
        );

        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime endOfDayExclusive = today.plusDays(1).atStartOfDay();
        summary.setTodayOrders(
                exportOrderRepository.findByCreatedDateBetweenOrderByCreatedDateDesc(startOfDay, endOfDayExclusive, PageRequest.of(0, pageSize)).stream()
                        .map(exportOrderMapper::toDto)
                        .toList()
        );

        summary.setBlockedQueue(List.of());
        summary.setWorkloadByAssignee(List.of());
        return summary;
    }

    @Override
    @Transactional(readOnly = true)
    public ExportManagementSummaryDTO getManagementSummaryForPartner(String partnerName) {
        ExportManagementSummaryDTO summary = new ExportManagementSummaryDTO();
        if (partnerName == null || partnerName.isBlank()) {
            return summary;
        }

        int pageSize = 10;
        List<ExportOrder> orders = exportOrderRepository.findByPartnerNameIgnoreCase(partnerName);
        Map<ExportStatus, Long> rawStatusCounts = orders.stream()
                .filter(order -> order.getStatus() != null)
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

        Comparator<ExportOrder> byCreatedDesc = Comparator.comparing(
                ExportOrder::getCreatedDate,
                Comparator.nullsLast(Comparator.reverseOrder())
        );

        summary.setCreatedOrders(
                orders.stream()
                        .filter(order -> order.getStatus() == ExportStatus.DRAFT)
                        .sorted(byCreatedDesc)
                        .limit(pageSize)
                        .map(exportOrderMapper::toDto)
                        .toList()
        );

        summary.setProcessingOrders(
                orders.stream()
                        .filter(order -> order.getStatus() == ExportStatus.PENDING_APPROVAL
                                || order.getStatus() == ExportStatus.PENDING_IMPORT
                                || order.getStatus() == ExportStatus.APPROVED
                                || order.getStatus() == ExportStatus.READY_TO_SHIP
                                || order.getStatus() == ExportStatus.IN_TRANSIT)
                        .sorted(byCreatedDesc)
                        .limit(pageSize)
                        .map(exportOrderMapper::toDto)
                        .toList()
        );

        summary.setCompletedOrders(
                orders.stream()
                        .filter(order -> order.getStatus() == ExportStatus.COMPLETED)
                        .sorted(byCreatedDesc)
                        .limit(pageSize)
                        .map(exportOrderMapper::toDto)
                        .toList()
        );

        LocalDate today = LocalDate.now();
        LocalDateTime startOfDay = today.atStartOfDay();
        LocalDateTime endOfDayExclusive = today.plusDays(1).atStartOfDay();
        summary.setTodayOrders(
                orders.stream()
                        .filter(order -> order.getCreatedDate() != null
                                && !order.getCreatedDate().isBefore(startOfDay)
                                && order.getCreatedDate().isBefore(endOfDayExclusive))
                        .sorted(byCreatedDesc)
                        .limit(pageSize)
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

    @Override
    @Transactional(readOnly = true)
    public ExportSyncInfoDTO getSyncInfo(Long exportOrderId) {
        ExportOrder order = findOrder(exportOrderId);
        return toSyncInfo(order);
    }

    @Override
    @Transactional
    public ExportSyncInfoDTO assignAssignee(Long exportOrderId, Long assigneeUserId) {
        if (assigneeUserId == null) {
            throw new IllegalArgumentException("Vui lòng nhập ID người xử lý.");
        }
        userRepository.findById(assigneeUserId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người xử lý: " + assigneeUserId));
        ExportOrder order = findOrder(exportOrderId);
        order.setAssignedTo(assigneeUserId);
        exportOrderRepository.save(order);
        return toSyncInfo(order);
    }

    @Override
    @Transactional(readOnly = true)
    public ExportHistoryPageDTO getRecentHistory(Integer days, Integer page, Integer size) {
        int safeDays = days == null || days <= 0 ? 7 : Math.min(days, 30);
        int safeSize = size == null || size <= 0 ? 10 : Math.min(size, 50);
        int safePage = page == null || page < 0 ? 0 : page;
        LocalDateTime cutoff = LocalDateTime.now().minusDays(safeDays);
        Page<AuditLog> logPage = auditLogRepository.findByEntityNameAndActionInAndCreatedAtAfter(
                "EXPORT_ORDER",
                List.of("CANCEL", "COMPLETE"),
                cutoff,
                PageRequest.of(safePage, safeSize, Sort.by("createdAt").descending())
        );
        List<AuditLog> logs = logPage.getContent();

        Map<Long, String> codeMap = exportOrderRepository.findAllById(
                        logs.stream()
                                .map(AuditLog::getEntityId)
                                .filter(Objects::nonNull)
                                .distinct()
                                .toList()
                ).stream()
                .collect(Collectors.toMap(ExportOrder::getId, ExportOrder::getExportCode));

        List<ExportHistoryItemDTO> items = logs.stream().map(log -> {
            ExportHistoryItemDTO dto = new ExportHistoryItemDTO();
            dto.setExportOrderId(log.getEntityId());
            dto.setExportCode(codeMap.getOrDefault(
                    log.getEntityId(),
                    log.getEntityId() == null ? null : "#" + log.getEntityId()
            ));
            dto.setAction(log.getAction());
            dto.setTimestamp(log.getCreatedAt());
            return dto;
        }).toList();

        ExportHistoryPageDTO pageDto = new ExportHistoryPageDTO();
        pageDto.setItems(items);
        pageDto.setPage(safePage);
        pageDto.setSize(safeSize);
        pageDto.setTotalPages(logPage.getTotalPages());
        pageDto.setTotalItems(logPage.getTotalElements());
        return pageDto;
    }

    private ExportOrder findOrder(Long exportOrderId) {
        return exportOrderRepository.findById(exportOrderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn xuất: " + exportOrderId));
    }

    private ExportSyncInfoDTO toSyncInfo(ExportOrder order) {
        ExportSyncInfoDTO dto = new ExportSyncInfoDTO();
        dto.setId(order.getId());
        dto.setExportCode(order.getExportCode());
        dto.setPartnerName(order.getPartnerName());
        dto.setWarehouseName(order.getWarehouseName());
        dto.setStatus(order.getStatus() == null ? null : order.getStatus().name());
        dto.setCreatedDate(order.getCreatedDate());
        dto.setCreatedBy(order.getCreatedBy());
        dto.setAssigneeUserId(order.getAssignedTo());
        if (order.getAssignedTo() != null) {
            userRepository.findById(order.getAssignedTo())
                    .ifPresent(user -> dto.setAssigneeUsername(user.getUsername()));
        }
        return dto;
    }

    private void transition(ExportOrder order, ExportStatus toStatus) {
        order.setStatus(toStatus);
        exportOrderRepository.save(order);
    }
}
