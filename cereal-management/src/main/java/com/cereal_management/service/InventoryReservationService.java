package com.cereal_management.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportOrderItem;
import com.cereal_management.model.ExportReservation;
import com.cereal_management.model.InventoryBatch;
import com.cereal_management.model.InventorySnapshot;
import com.cereal_management.model.InventoryTransaction;
import com.cereal_management.model.Product;
import com.cereal_management.model.User;
import com.cereal_management.repository.ExportReservationRepository;
import com.cereal_management.repository.InventoryBatchRepository;
import com.cereal_management.repository.InventorySnapshotRepository;
import com.cereal_management.repository.InventoryTransactionRepository;
import com.cereal_management.repository.ProductRepository;
import com.cereal_management.repository.UserRepository;

@Service
public class InventoryReservationService {

    private final InventoryBatchRepository inventoryBatchRepository;
    private final ExportReservationRepository exportReservationRepository;
    private final InventoryTransactionRepository inventoryTransactionRepository;
    private final InventorySnapshotRepository inventorySnapshotRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public InventoryReservationService(
            InventoryBatchRepository inventoryBatchRepository,
            ExportReservationRepository exportReservationRepository,
            InventoryTransactionRepository inventoryTransactionRepository,
            InventorySnapshotRepository inventorySnapshotRepository,
            ProductRepository productRepository,
            UserRepository userRepository,
            NotificationService notificationService
    ) {
        this.inventoryBatchRepository = inventoryBatchRepository;
        this.exportReservationRepository = exportReservationRepository;
        this.inventoryTransactionRepository = inventoryTransactionRepository;
        this.inventorySnapshotRepository = inventorySnapshotRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public void reserveForOrder(ExportOrder order, List<ExportOrderItem> items, Long warehouseId) {
        if (order == null || order.getId() == null) {
            throw new IllegalArgumentException("Đơn xuất không hợp lệ.");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalStateException("Đơn xuất chưa có dòng hàng.");
        }
        if (warehouseId == null) {
            throw new IllegalStateException("Không xác định kho cho đơn xuất.");
        }
        if (exportReservationRepository.existsByExportOrderId(order.getId())) {
            return;
        }

        Map<Long, Product> productMap = productRepository.findAllById(
                items.stream().map(ExportOrderItem::getProductId).toList()
        ).stream().collect(Collectors.toMap(Product::getProductId, p -> p));

        for (ExportOrderItem item : items) {
            Product product = productMap.get(item.getProductId());
            int required = UnitConversion.toKg(item.getQuantity(), product == null ? null : product.getUnit());
            if (required <= 0) {
                continue;
            }
            List<InventoryBatch> batches = inventoryBatchRepository.findFefoBatches(item.getProductId(), warehouseId);
            long available = batches.stream()
                    .map(batch -> {
                        int qty = batch.getQuantity() == null ? 0 : batch.getQuantity();
                        int reserved = batch.getReservedQuantity() == null ? 0 : batch.getReservedQuantity();
                        return Math.max(0, qty - reserved);
                    })
                    .mapToLong(Integer::longValue)
                    .sum();
            if (available < required) {
                notificationService.createExportShortageAlert(
                        order.getExportCode(),
                        item.getProductId(),
                        product == null ? null : product.getProductName(),
                        required,
                        available
                );
                throw new IllegalStateException("Tồn kho khả dụng không đủ cho sản phẩm ID: " + item.getProductId());
            }
        }

        for (ExportOrderItem item : items) {
            Product product = productMap.get(item.getProductId());
            int remaining = UnitConversion.toKg(item.getQuantity(), product == null ? null : product.getUnit());
            if (remaining <= 0) {
                continue;
            }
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
                int reserveQty = Math.min(available, remaining);
                batch.setReservedQuantity(reserved + reserveQty);
                inventoryBatchRepository.save(batch);

                ExportReservation reservation = new ExportReservation();
                reservation.setExportOrderId(order.getId());
                reservation.setBatchId(batch.getBatchId());
                reservation.setProductId(item.getProductId());
                reservation.setReservedQuantity(reserveQty);
                reservation.setCreatedAt(LocalDateTime.now());
                exportReservationRepository.save(reservation);

                remaining -= reserveQty;
            }
            if (remaining > 0) {
                notificationService.createExportShortageAlert(
                        order.getExportCode(),
                        item.getProductId(),
                        product == null ? null : product.getProductName(),
                        remaining,
                        0
                );
                throw new IllegalStateException("Tồn kho khả dụng không đủ cho sản phẩm ID: " + item.getProductId());
            }
        }
    }

    @Transactional
    public void releaseForOrder(Long orderId) {
        if (orderId == null) {
            return;
        }
        List<ExportReservation> reservations = exportReservationRepository.findByExportOrderId(orderId);
        if (reservations.isEmpty()) {
            return;
        }
        for (ExportReservation reservation : reservations) {
            InventoryBatch batch = inventoryBatchRepository.findById(reservation.getBatchId()).orElse(null);
            if (batch == null) {
                continue;
            }
            int reserved = batch.getReservedQuantity() == null ? 0 : batch.getReservedQuantity();
            int release = reservation.getReservedQuantity() == null ? 0 : reservation.getReservedQuantity();
            batch.setReservedQuantity(Math.max(0, reserved - release));
            inventoryBatchRepository.save(batch);
        }
        exportReservationRepository.deleteByExportOrderId(orderId);
    }

    @Transactional
    public boolean applyReservationToCompletion(
            ExportOrder order,
            Long warehouseId,
            String completedBy
    ) {
        if (order == null || order.getId() == null) {
            return false;
        }
        List<ExportReservation> reservations = exportReservationRepository.findByExportOrderId(order.getId());
        if (reservations.isEmpty()) {
            return false;
        }

        Long userId = resolveUserId(completedBy);
        for (ExportReservation reservation : reservations) {
            int qty = reservation.getReservedQuantity() == null ? 0 : reservation.getReservedQuantity();
            if (qty <= 0) {
                continue;
            }
            InventoryBatch batch = inventoryBatchRepository.findById(reservation.getBatchId())
                    .orElseThrow(() -> new IllegalStateException("Không tìm thấy batch cho reservation."));
            int currentQty = batch.getQuantity() == null ? 0 : batch.getQuantity();
            int currentReserved = batch.getReservedQuantity() == null ? 0 : batch.getReservedQuantity();
            if (currentQty < qty) {
                String productName = productRepository.findById(reservation.getProductId())
                        .map(Product::getProductName)
                        .orElse(null);
                notificationService.createExportShortageAlert(
                        order.getExportCode(),
                        reservation.getProductId(),
                        productName,
                        qty,
                        currentQty
                );
                throw new IllegalStateException("Tồn batch không đủ để hoàn tất.");
            }
            batch.setQuantity(currentQty - qty);
            batch.setReservedQuantity(Math.max(0, currentReserved - qty));
            inventoryBatchRepository.save(batch);

            InventoryTransaction transaction = new InventoryTransaction();
            transaction.setBatchId(batch.getBatchId());
            transaction.setUserId(userId);
            transaction.setTransactionType("EXPORT");
            transaction.setQuantity(-qty);
            transaction.setTransactionDate(LocalDateTime.now());
            transaction.setNote("Export order " + order.getExportCode());
            inventoryTransactionRepository.save(transaction);
        }

        List<Long> productIds = reservations.stream()
                .map(ExportReservation::getProductId)
                .distinct()
                .toList();
        for (Long productId : productIds) {
            long total = inventoryBatchRepository.sumQuantityByProductIdAndWarehouseId(productId, warehouseId);
            InventorySnapshot snapshot = inventorySnapshotRepository
                    .findTopByProductIdAndWarehouseIdOrderBySnapshotDateDescSnapshotIdDesc(productId, warehouseId)
                    .orElseGet(() -> {
                        InventorySnapshot s = new InventorySnapshot();
                        s.setProductId(productId);
                        s.setWarehouseId(warehouseId);
                        s.setTotalQuantity(0);
                        return s;
                    });
            snapshot.setTotalQuantity((int) total);
            snapshot.setSnapshotDate(LocalDate.now());
            inventorySnapshotRepository.save(snapshot);
        }

        exportReservationRepository.deleteByExportOrderId(order.getId());
        return true;
    }

    private Long resolveUserId(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalStateException("Không xác định người thực hiện.");
        }
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy người dùng: " + username));
        return user.getUserId();
    }
}
