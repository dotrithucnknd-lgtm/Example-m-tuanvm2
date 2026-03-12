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
import com.cereal_management.model.InventorySnapshot;
import com.cereal_management.model.Product;
import com.cereal_management.repository.ExportOrderItemRepository;
import com.cereal_management.repository.ExportOrderRepository;
import com.cereal_management.repository.InventorySnapshotRepository;
import com.cereal_management.repository.ProductRepository;
import com.cereal_management.repository.WarehouseRepository;
import com.cereal_management.repository.specification.ExportOrderSpecifications;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ExportOrderServiceImpl implements ExportOrderService {

    private final ExportOrderRepository exportOrderRepository;
    private final ExportOrderItemRepository exportOrderItemRepository;
    private final InventorySnapshotRepository inventorySnapshotRepository;
    private final WarehouseRepository warehouseRepository;
    private final ProductRepository productRepository;

    public ExportOrderServiceImpl(
            ExportOrderRepository exportOrderRepository,
            ExportOrderItemRepository exportOrderItemRepository,
            InventorySnapshotRepository inventorySnapshotRepository,
            WarehouseRepository warehouseRepository,
            ProductRepository productRepository
    ) {
        this.exportOrderRepository = exportOrderRepository;
        this.exportOrderItemRepository = exportOrderItemRepository;
        this.inventorySnapshotRepository = inventorySnapshotRepository;
        this.warehouseRepository = warehouseRepository;
        this.productRepository = productRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ExportOrder> findExportOrders(String keyword, ExportStatus status, Pageable pageable) {
        Specification<ExportOrder> specification = Specification
                .where(ExportOrderSpecifications.search(keyword))
                .and(ExportOrderSpecifications.hasStatus(status));
        return exportOrderRepository.findAll(specification, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public ExportOrder findById(Long id) {
        return exportOrderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn xuất: " + id));
    }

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

    @Override
    @Transactional
    public ExportOrder submitForApproval(Long id, boolean canApproveImmediately) {
        ExportOrder order = findById(id);

        if (order.getStatus() == ExportStatus.COMPLETED
                || order.getStatus() == ExportStatus.IN_TRANSIT
                || order.getStatus() == ExportStatus.CANCELLED) {
            throw new IllegalStateException("Đơn đã xuất/hoàn tất/hủy chỉ được xem.");
        }
        if (order.getStatus() != ExportStatus.DRAFT) {
            throw new IllegalStateException("Chỉ đơn Bản nháp mới được gửi duyệt.");
        }

        if (canApproveImmediately) {
            order.setStatus(ExportStatus.APPROVED);
            return exportOrderRepository.save(order);
        }

        order.setStatus(ExportStatus.PENDING_APPROVAL);
        return exportOrderRepository.save(order);
    }

    @Override
    @Transactional
    public ExportOrder approveOrder(Long id) {
        ExportOrder order = findById(id);

        if (order.getStatus() == ExportStatus.COMPLETED
                || order.getStatus() == ExportStatus.IN_TRANSIT
                || order.getStatus() == ExportStatus.CANCELLED) {
            throw new IllegalStateException("Đơn đã xuất/hoàn tất/hủy chỉ được xem.");
        }
        if (order.getStatus() != ExportStatus.DRAFT && order.getStatus() != ExportStatus.PENDING_APPROVAL) {
            throw new IllegalStateException("Chỉ đơn Bản nháp hoặc Chờ duyệt mới được duyệt.");
        }

        order.setStatus(ExportStatus.APPROVED);
        return exportOrderRepository.save(order);
    }

    @Override
    @Transactional
    public ExportOrder completeOrder(Long id) {
        ExportOrder order = findById(id);

        if (order.getStatus() == ExportStatus.COMPLETED || order.getStatus() == ExportStatus.CANCELLED) {
            throw new IllegalStateException("Đơn đã hoàn tất/hủy chỉ được xem.");
        }
        if (order.getStatus() != ExportStatus.IN_TRANSIT) {
            throw new IllegalStateException("Chỉ đơn Đang xuất mới được hoàn tất.");
        }

        Long warehouseId = warehouseRepository.findByWarehouseName(order.getWarehouseName())
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy kho tương ứng với đơn xuất."))
                .getWarehouseId();

        List<ExportOrderItem> items = exportOrderItemRepository.findByExportOrderId(order.getId());
        if (items.isEmpty()) {
            throw new IllegalStateException("Đơn xuất chưa có dòng hàng.");
        }

        Map<Long, Product> productMap = productRepository.findAllById(
                items.stream().map(ExportOrderItem::getProductId).toList()
        ).stream().collect(Collectors.toMap(Product::getProductId, p -> p));

        // Kiem tra ton kho truoc khi tru ton (quy doi ve kg).
        for (ExportOrderItem item : items) {
            InventorySnapshot snapshot = inventorySnapshotRepository
                    .findTopByProductIdAndWarehouseIdOrderBySnapshotDateDescSnapshotIdDesc(
                            item.getProductId(),
                            warehouseId
                    )
                    .orElseThrow(() -> new IllegalStateException("Không tìm thấy snapshot tồn kho cho sản phẩm."));

            int available = snapshot.getTotalQuantity() == null ? 0 : snapshot.getTotalQuantity();
            Product product = productMap.get(item.getProductId());
            int required = UnitConversion.toKg(item.getQuantity(), product == null ? null : product.getUnit());
            if (available < required) {
                throw new IllegalStateException("Tồn kho không đủ cho sản phẩm ID: " + item.getProductId());
            }
        }

        // Tru ton kho sau khi da check hop le.
        for (ExportOrderItem item : items) {
            InventorySnapshot snapshot = inventorySnapshotRepository
                    .findTopByProductIdAndWarehouseIdOrderBySnapshotDateDescSnapshotIdDesc(
                            item.getProductId(),
                            warehouseId
                    )
                    .orElseThrow(() -> new IllegalStateException("Không tìm thấy snapshot tồn kho cho sản phẩm."));

            int currentQty = snapshot.getTotalQuantity() == null ? 0 : snapshot.getTotalQuantity();
            Product product = productMap.get(item.getProductId());
            int required = UnitConversion.toKg(item.getQuantity(), product == null ? null : product.getUnit());
            snapshot.setTotalQuantity(currentQty - required);
            snapshot.setSnapshotDate(LocalDate.now());
            inventorySnapshotRepository.save(snapshot);
        }

        order.setStatus(ExportStatus.COMPLETED);
        return exportOrderRepository.save(order);
    }

    @Override
    @Transactional
    public ExportOrder cancelOrder(Long id) {
        ExportOrder order = findById(id);

        if (order.getStatus() == ExportStatus.COMPLETED || order.getStatus() == ExportStatus.CANCELLED) {
            throw new IllegalStateException("Đơn đã hoàn tất/hủy chỉ được xem.");
        }
        if (order.getStatus() == ExportStatus.IN_TRANSIT) {
            throw new IllegalStateException("Đơn đang xuất không thể hủy.");
        }

        order.setStatus(ExportStatus.CANCELLED);
        return exportOrderRepository.save(order);
    }
}
