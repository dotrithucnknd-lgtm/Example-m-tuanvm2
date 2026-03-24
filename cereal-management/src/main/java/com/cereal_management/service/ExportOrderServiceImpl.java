package com.cereal_management.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cereal_management.dto.ExportOrderItemView;
import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportOrderItem;
import com.cereal_management.model.ExportStatus;
import com.cereal_management.model.InventoryBatch;
import com.cereal_management.model.InventorySnapshot;
import com.cereal_management.model.InventoryTransaction;
import com.cereal_management.model.Product;
import com.cereal_management.model.User;
import com.cereal_management.repository.ExportOrderItemRepository;
import com.cereal_management.repository.ExportOrderRepository;
import com.cereal_management.repository.InventoryBatchRepository;
import com.cereal_management.repository.InventorySnapshotRepository;
import com.cereal_management.repository.InventoryTransactionRepository;
import com.cereal_management.repository.ProductRepository;
import com.cereal_management.repository.UserRepository;
import com.cereal_management.repository.WarehouseRepository;
import com.cereal_management.repository.specification.ExportOrderSpecifications;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Xu ly nghiep vu don xuat: tim kiem, duyet, hoan tat, huy va cap nhat ton kho.
 */
@Service
public class ExportOrderServiceImpl implements ExportOrderService {

    private final ExportOrderRepository exportOrderRepository;
    private final ExportOrderItemRepository exportOrderItemRepository;
    private final InventorySnapshotRepository inventorySnapshotRepository;
    private final InventoryBatchRepository inventoryBatchRepository;
    private final InventoryTransactionRepository inventoryTransactionRepository;
    private final WarehouseRepository warehouseRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final InventoryReservationService inventoryReservationService;
    private final NotificationService notificationService;

    public ExportOrderServiceImpl(
            ExportOrderRepository exportOrderRepository,
            ExportOrderItemRepository exportOrderItemRepository,
            InventorySnapshotRepository inventorySnapshotRepository,
            InventoryBatchRepository inventoryBatchRepository,
            InventoryTransactionRepository inventoryTransactionRepository,
            WarehouseRepository warehouseRepository,
            ProductRepository productRepository,
            UserRepository userRepository,
            InventoryReservationService inventoryReservationService,
            NotificationService notificationService
    ) {
        this.exportOrderRepository = exportOrderRepository;
        this.exportOrderItemRepository = exportOrderItemRepository;
        this.inventorySnapshotRepository = inventorySnapshotRepository;
        this.inventoryBatchRepository = inventoryBatchRepository;
        this.inventoryTransactionRepository = inventoryTransactionRepository;
        this.warehouseRepository = warehouseRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.inventoryReservationService = inventoryReservationService;
        this.notificationService = notificationService;
    }

    /**
     * Tim kiem don xuat theo tu khoa va trang thai.
     */
    @Override
    @Transactional(readOnly = true)
    public Page<ExportOrder> findExportOrders(String keyword, ExportStatus status, Pageable pageable) {
        Specification<ExportOrder> specification = Specification
                .where(ExportOrderSpecifications.search(keyword))
                .and(ExportOrderSpecifications.hasStatus(status));
        return exportOrderRepository.findAll(specification, pageable);
    }

    /**
     * Lay don xuat theo id, neu khong co se bao loi.
     */
    @Override
    @Transactional(readOnly = true)
    public ExportOrder findById(Long id) {
        return exportOrderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn xuất: " + id));
    }

    /**
     * Lay danh sach dong hang cua don xuat theo id.
     */
    @Override
    @Transactional(readOnly = true)
    public List<ExportOrderItemView> findItemsByOrderId(Long id) {
        List<ExportOrderItem> items = exportOrderItemRepository.findByExportOrderId(id);
        if (items.isEmpty()) {
            return List.of();
        }

        List<Long> productIds = items.stream().map(ExportOrderItem::getProductId).toList();
        Map<Long, Product> productMap = productRepository.findAllById(productIds).stream()
                .collect(Collectors.toMap(Product::getProductId, p -> p));

        return items.stream()
                .map(item -> new ExportOrderItemView(
                        productMap.containsKey(item.getProductId())
                                ? productMap.get(item.getProductId()).getProductName()
                                : "Sản phẩm #" + item.getProductId(),
                        item.getQuantity(),
                        productMap.containsKey(item.getProductId())
                                ? productMap.get(item.getProductId()).getUnit()
                                : "-"))
                .toList();
    }

    /**
     * Chuyen don DRAFT sang PENDING_APPROVAL.
     */
    @Override
    @Transactional
    public ExportOrder submitForApproval(Long id, boolean canApproveImmediately) {
        ExportOrder order = findById(id);

        if (order.getStatus() == ExportStatus.COMPLETED
                || order.getStatus() == ExportStatus.CANCELLED) {
            throw new IllegalStateException("Đơn đã xuất/hoàn tất/hủy chỉ được xem.");
        }
        if (order.getStatus() != ExportStatus.DRAFT) {
            throw new IllegalStateException("Chỉ đơn Bản nháp mới được gửi duyệt.");
        }

        order.setStatus(ExportStatus.PENDING_APPROVAL);
        return exportOrderRepository.save(order);
    }

    /**
     * Duyet don xuat: kiem tra ton, tach don neu thieu hang, giu cho ton kho.
     */
    @Override
    @Transactional
    public ExportOrder approveOrder(Long id) {
        ExportOrder order = findById(id);

        if (order.getStatus() == ExportStatus.COMPLETED
                || order.getStatus() == ExportStatus.CANCELLED) {
            throw new IllegalStateException("Đơn đã xuất/hoàn tất/hủy chỉ được xem.");
        }
        if (order.getStatus() != ExportStatus.PENDING_APPROVAL) {
            throw new IllegalStateException("Chỉ đơn Chờ duyệt mới được duyệt.");
        }

        Long warehouseId = resolveWarehouseId(order);
        if (order.getWarehouseId() == null) {
            order.setWarehouseId(warehouseId);
        }
        List<ExportOrderItem> items = exportOrderItemRepository.findByExportOrderId(order.getId());
        if (items.isEmpty()) {
            throw new IllegalStateException("Đơn xuất chưa có dòng hàng.");
        }

        Map<Long, Product> productMap = productRepository.findAllById(
                items.stream().map(ExportOrderItem::getProductId).toList()
        ).stream().collect(Collectors.toMap(Product::getProductId, p -> p));

        SplitResult split = splitByAvailability(items, productMap, warehouseId);

        if (split.readyItems.isEmpty()) {
            order.setStatus(ExportStatus.PENDING_IMPORT);
            exportOrderRepository.save(order);
            notifyImportRequest(order, split.pendingItems, productMap);
            return order;
        }

        replaceOrderItems(order.getId(), split.readyItems);
        order.setTotalQuantity(calculateTotalKg(split.readyItems, productMap));
        order.setStatus(ExportStatus.APPROVED);
        ExportOrder saved = exportOrderRepository.save(order);
        inventoryReservationService.reserveForOrder(saved, split.readyItems, warehouseId);

        if (!split.pendingItems.isEmpty()) {
            ExportOrder pendingOrder = buildPendingOrder(order, split.pendingItems, productMap);
            ExportOrder savedPending = exportOrderRepository.save(pendingOrder);
            saveOrderItems(savedPending.getId(), split.pendingItems);
            notifyImportRequest(savedPending, split.pendingItems, productMap);
        }

        return saved;
    }

    /**
     * Hoan tat don xuat: tru ton theo FEFO va cap nhat snapshot.
     */
    @Override
    @Transactional
    public ExportOrder completeOrder(Long id, String completedBy) {
        ExportOrder order = findById(id);

        if (order.getStatus() == ExportStatus.COMPLETED || order.getStatus() == ExportStatus.CANCELLED) {
            throw new IllegalStateException("Đơn đã hoàn tất/hủy chỉ được xem.");
        }
        if (order.getStatus() != ExportStatus.APPROVED) {
            throw new IllegalStateException("Chỉ đơn Chờ xuất kho mới được hoàn tất.");
        }

        Long warehouseId = resolveWarehouseId(order);

        List<ExportOrderItem> items = exportOrderItemRepository.findByExportOrderId(order.getId());
        if (items.isEmpty()) {
            throw new IllegalStateException("Đơn xuất chưa có dòng hàng.");
        }

        Map<Long, Product> productMap = productRepository.findAllById(
                items.stream().map(ExportOrderItem::getProductId).toList()
        ).stream().collect(Collectors.toMap(Product::getProductId, p -> p));

        boolean appliedReservation = inventoryReservationService.applyReservationToCompletion(
                order,
                warehouseId,
                completedBy
        );
        if (appliedReservation) {
            order.setStatus(ExportStatus.COMPLETED);
            return exportOrderRepository.save(order);
        }

        Long userId = resolveUserId(completedBy);

        // Kiem tra ton kho theo FEFO (quy doi ve kg) truoc khi tru ton.
        for (ExportOrderItem item : items) {
            Product product = productMap.get(item.getProductId());
            int required = UnitConversion.toKg(item.getQuantity(), product == null ? null : product.getUnit());
            List<InventoryBatch> batches = inventoryBatchRepository.findFefoBatches(item.getProductId(), warehouseId);
            long available = batches.stream()
                    .mapToLong(batch -> {
                        int qty = batch.getQuantity() == null ? 0 : batch.getQuantity();
                        int reserved = batch.getReservedQuantity() == null ? 0 : batch.getReservedQuantity();
                        return Math.max(0, qty - reserved);
                    })
                    .sum();
            if (available < required) {
                notificationService.createExportShortageAlert(
                        order.getExportCode(),
                        item.getProductId(),
                        product == null ? null : product.getProductName(),
                        required,
                        available
                );
                throw new IllegalStateException("Tồn kho không đủ cho sản phẩm ID: " + item.getProductId());
            }
        }

        // Tru ton theo FEFO va ghi log giao dich.
        for (ExportOrderItem item : items) {
            Product product = productMap.get(item.getProductId());
            int remaining = UnitConversion.toKg(item.getQuantity(), product == null ? null : product.getUnit());
            List<InventoryBatch> batches = inventoryBatchRepository.findFefoBatches(item.getProductId(), warehouseId);
            for (InventoryBatch batch : batches) {
                if (remaining <= 0) {
                    break;
                }
                int qty = batch.getQuantity() == null ? 0 : batch.getQuantity();
                int reserved = batch.getReservedQuantity() == null ? 0 : batch.getReservedQuantity();
                int available = Math.max(0, qty - reserved);
                if (available <= 0) {
                    continue;
                }
                int deduct = Math.min(available, remaining);
                batch.setQuantity(qty - deduct);
                inventoryBatchRepository.save(batch);

                InventoryTransaction transaction = new InventoryTransaction();
                transaction.setBatchId(batch.getBatchId());
                transaction.setUserId(userId);
                transaction.setTransactionType("EXPORT");
                transaction.setQuantity(-deduct);
                transaction.setTransactionDate(java.time.LocalDateTime.now());
                transaction.setNote("Export order " + order.getExportCode());
                inventoryTransactionRepository.save(transaction);

                remaining -= deduct;
            }
            if (remaining > 0) {
                notificationService.createExportShortageAlert(
                        order.getExportCode(),
                        item.getProductId(),
                        product == null ? null : product.getProductName(),
                        remaining,
                        0
                );
                throw new IllegalStateException("Tồn kho không đủ cho sản phẩm ID: " + item.getProductId());
            }
        }

        // Cap nhat snapshot theo tong ton batch sau khi tru.
        for (Long productId : items.stream().map(ExportOrderItem::getProductId).distinct().toList()) {
            long total = inventoryBatchRepository.sumQuantityByProductIdAndWarehouseId(productId, warehouseId);
            InventorySnapshot snapshot = inventorySnapshotRepository
                    .findTopByProductIdAndWarehouseIdOrderBySnapshotDateDescSnapshotIdDesc(productId, warehouseId)
                    .orElseGet(() -> {
                        InventorySnapshot created = new InventorySnapshot();
                        created.setProductId(productId);
                        created.setWarehouseId(warehouseId);
                        return created;
                    });
            snapshot.setTotalQuantity((int) total);
            snapshot.setSnapshotDate(LocalDate.now());
            inventorySnapshotRepository.save(snapshot);
        }

        order.setStatus(ExportStatus.COMPLETED);
        return exportOrderRepository.save(order);
    }

    private Long resolveUserId(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalStateException("Không xác định người thực hiện.");
        }
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy người dùng: " + username));
        return user.getUserId();
    }

    /**
     * Huy don xuat va giai phong ton da giu (neu co).
     */
    @Override
    @Transactional
    public ExportOrder cancelOrder(Long id) {
        ExportOrder order = findById(id);

        if (order.getStatus() == ExportStatus.COMPLETED || order.getStatus() == ExportStatus.CANCELLED) {
            throw new IllegalStateException("Đơn đã hoàn tất/hủy chỉ được xem.");
        }
        if (order.getStatus() != ExportStatus.DRAFT
                && order.getStatus() != ExportStatus.PENDING_APPROVAL
                && order.getStatus() != ExportStatus.PENDING_IMPORT
                && order.getStatus() != ExportStatus.APPROVED) {
            throw new IllegalStateException("Chỉ đơn Bản nháp/Chờ duyệt/Chờ nhập hàng/Chờ xuất kho mới được hủy.");
        }

        order.setStatus(ExportStatus.CANCELLED);
        ExportOrder saved = exportOrderRepository.save(order);
        inventoryReservationService.releaseForOrder(order.getId());
        return saved;
    }

    /**
     * Tu choi don xuat ve DRAFT hoac CANCELLED.
     */
    @Override
    @Transactional
    public ExportOrder rejectOrder(Long id, ExportStatus targetStatus) {
        ExportOrder order = findById(id);

        if (targetStatus == null
                || (targetStatus != ExportStatus.CANCELLED && targetStatus != ExportStatus.DRAFT)) {
            throw new IllegalArgumentException("Trạng thái từ chối không hợp lệ.");
        }
        if (order.getStatus() == ExportStatus.COMPLETED || order.getStatus() == ExportStatus.CANCELLED) {
            throw new IllegalStateException("Đơn đã hoàn tất/hủy chỉ được xem.");
        }
        if (order.getStatus() != ExportStatus.PENDING_APPROVAL) {
            throw new IllegalStateException("Chỉ đơn Chờ duyệt mới được từ chối.");
        }

        order.setStatus(targetStatus);
        ExportOrder saved = exportOrderRepository.save(order);
        if (targetStatus == ExportStatus.CANCELLED) {
            inventoryReservationService.releaseForOrder(order.getId());
        }
        return saved;
    }

    private void reserveForOrder(ExportOrder order) {
        Long warehouseId = resolveWarehouseId(order);
        List<ExportOrderItem> items = exportOrderItemRepository.findByExportOrderId(order.getId());
        inventoryReservationService.reserveForOrder(order, items, warehouseId);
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

    private SplitResult splitByAvailability(
            List<ExportOrderItem> items,
            Map<Long, Product> productMap,
            Long warehouseId
    ) {
        Map<Long, Long> availableByProduct = new HashMap<>();
        for (ExportOrderItem item : items) {
            Long productId = item.getProductId();
            if (availableByProduct.containsKey(productId)) {
                continue;
            }
            List<InventoryBatch> batches = inventoryBatchRepository.findFefoBatches(productId, warehouseId);
            long available = batches.stream()
                    .mapToLong(batch -> {
                        int qty = batch.getQuantity() == null ? 0 : batch.getQuantity();
                        int reserved = batch.getReservedQuantity() == null ? 0 : batch.getReservedQuantity();
                        return Math.max(0, qty - reserved);
                    })
                    .sum();
            availableByProduct.put(productId, available);
        }

        List<ExportOrderItem> readyItems = new ArrayList<>();
        List<ExportOrderItem> pendingItems = new ArrayList<>();

        for (ExportOrderItem item : items) {
            Long productId = item.getProductId();
            Product product = productMap.get(productId);
            String unit = product == null ? null : product.getUnit();
            int requestedQty = item.getQuantity() == null ? 0 : item.getQuantity();
            if (requestedQty <= 0) {
                continue;
            }

            long availableKg = availableByProduct.getOrDefault(productId, 0L);
            int requiredKg = UnitConversion.toKg(requestedQty, unit);

            if (availableKg <= 0) {
                pendingItems.add(copyItem(item, requestedQty));
                continue;
            }

            if (availableKg >= requiredKg) {
                readyItems.add(copyItem(item, requestedQty));
                availableByProduct.put(productId, availableKg - requiredKg);
                continue;
            }

            int unitFactor = Math.max(1, UnitConversion.toKg(1, unit));
            int availableUnits = (int) Math.min(requestedQty, availableKg / unitFactor);
            if (availableUnits <= 0) {
                pendingItems.add(copyItem(item, requestedQty));
                continue;
            }

            readyItems.add(copyItem(item, availableUnits));
            int pendingQty = requestedQty - availableUnits;
            if (pendingQty > 0) {
                pendingItems.add(copyItem(item, pendingQty));
            }
            availableByProduct.put(productId, Math.max(0L, availableKg - (long) availableUnits * unitFactor));
        }

        return new SplitResult(readyItems, pendingItems);
    }

    private ExportOrderItem copyItem(ExportOrderItem source, int quantity) {
        ExportOrderItem item = new ExportOrderItem();
        item.setProductId(source.getProductId());
        item.setQuantity(quantity);
        item.setHsCode(source.getHsCode());
        item.setEccnCode(source.getEccnCode());
        return item;
    }

    private void replaceOrderItems(Long orderId, List<ExportOrderItem> items) {
        exportOrderItemRepository.deleteByExportOrderId(orderId);
        saveOrderItems(orderId, items);
    }

    private void saveOrderItems(Long orderId, List<ExportOrderItem> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        for (ExportOrderItem item : items) {
            item.setExportOrderId(orderId);
            exportOrderItemRepository.save(item);
        }
    }

    private int calculateTotalKg(List<ExportOrderItem> items, Map<Long, Product> productMap) {
        int total = 0;
        for (ExportOrderItem item : items) {
            if (item == null || item.getQuantity() == null || item.getQuantity() <= 0) {
                continue;
            }
            Product product = productMap.get(item.getProductId());
            total += UnitConversion.toKg(item.getQuantity(), product == null ? null : product.getUnit());
        }
        return total;
    }

    private ExportOrder buildPendingOrder(
            ExportOrder source,
            List<ExportOrderItem> pendingItems,
            Map<Long, Product> productMap
    ) {
        ExportOrder pending = new ExportOrder();
        pending.setExportCode(buildPendingExportCode(source.getExportCode()));
        pending.setPartnerName(source.getPartnerName());
        pending.setWarehouseName(source.getWarehouseName());
        pending.setWarehouseId(source.getWarehouseId());
        pending.setDestinationCountry(source.getDestinationCountry());
        pending.setTransportMode(source.getTransportMode());
        pending.setIncoterm(source.getIncoterm());
        pending.setExportDate(source.getExportDate());
        pending.setAssignedTo(source.getAssignedTo());
        pending.setTotalQuantity(calculateTotalKg(pendingItems, productMap));
        pending.setStatus(ExportStatus.PENDING_IMPORT);
        pending.setCreatedDate(LocalDateTime.now());
        pending.setCreatedBy(source.getCreatedBy());
        return pending;
    }

    private String buildPendingExportCode(String exportCode) {
        String base = exportCode == null ? "EXP" : exportCode.trim();
        String suffix = "-PENDING";
        int maxLen = 50;
        if (base.length() + suffix.length() <= maxLen) {
            return base + suffix;
        }
        if (maxLen <= suffix.length()) {
            return suffix.substring(0, maxLen);
        }
        return base.substring(0, maxLen - suffix.length()) + suffix;
    }

    private void notifyImportRequest(
            ExportOrder pendingOrder,
            List<ExportOrderItem> pendingItems,
            Map<Long, Product> productMap
    ) {
        if (pendingOrder == null || pendingItems == null || pendingItems.isEmpty()) {
            return;
        }
        String title = "Yeu cau nhap bu cho don xuat";
        StringBuilder content = new StringBuilder();
        content.append("Don ")
                .append(pendingOrder.getExportCode() == null ? "-" : pendingOrder.getExportCode())
                .append(" dang thieu hang. Vui long nhap bu: ");
        boolean first = true;
        for (ExportOrderItem item : pendingItems) {
            if (item.getQuantity() == null || item.getQuantity() <= 0) {
                continue;
            }
            Product product = productMap.get(item.getProductId());
            if (!first) {
                content.append("; ");
            }
            content.append(product == null ? ("San pham #" + item.getProductId()) : product.getProductName())
                    .append(" - ")
                    .append(item.getQuantity())
                    .append(" ")
                    .append(product == null || product.getUnit() == null ? "" : product.getUnit());
            first = false;
        }
        String digestKey = "IMPORT_REQUEST:" + (pendingOrder.getExportCode() == null ? pendingOrder.getId() : pendingOrder.getExportCode());
        notificationService.createWithDigest(
                title,
                content.toString(),
                com.cereal_management.model.NotificationType.MANAGEMENT,
                "WAREHOUSE_MANAGER",
                digestKey,
                NotificationService.DigestMode.DAILY,
                "EXPORT_ORDER",
                pendingOrder.getId()
        );
    }

    private static class SplitResult {
        private final List<ExportOrderItem> readyItems;
        private final List<ExportOrderItem> pendingItems;

        private SplitResult(List<ExportOrderItem> readyItems, List<ExportOrderItem> pendingItems) {
            this.readyItems = readyItems;
            this.pendingItems = pendingItems;
        }
    }

}
