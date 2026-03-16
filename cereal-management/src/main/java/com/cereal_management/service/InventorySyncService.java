package com.cereal_management.service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cereal_management.dto.InventorySnapshotAggregate;
import com.cereal_management.dto.InventorySnapshotPairView;
import com.cereal_management.model.InventorySnapshot;
import com.cereal_management.repository.InventoryBatchRepository;
import com.cereal_management.repository.InventorySnapshotRepository;

@Service
public class InventorySyncService {

    private final InventoryBatchRepository inventoryBatchRepository;
    private final InventorySnapshotRepository inventorySnapshotRepository;

    public InventorySyncService(
            InventoryBatchRepository inventoryBatchRepository,
            InventorySnapshotRepository inventorySnapshotRepository
    ) {
        this.inventoryBatchRepository = inventoryBatchRepository;
        this.inventorySnapshotRepository = inventorySnapshotRepository;
    }

    @Transactional
    public InventorySyncResult syncSnapshotsFromBatches() {
        List<InventorySnapshotAggregate> aggregates =
                inventoryBatchRepository.aggregateQuantityByProductAndWarehouse();

        Map<ProductWarehouseKey, Integer> totals = new HashMap<>();
        for (InventorySnapshotAggregate row : aggregates) {
            if (row.getProductId() == null || row.getWarehouseId() == null) {
                continue;
            }
            int qty = row.getTotalQuantity() == null ? 0 : row.getTotalQuantity().intValue();
            totals.put(new ProductWarehouseKey(row.getProductId(), row.getWarehouseId()), qty);
        }

        LocalDate today = LocalDate.now();
        int created = 0;
        int updated = 0;

        for (Map.Entry<ProductWarehouseKey, Integer> entry : totals.entrySet()) {
            ProductWarehouseKey key = entry.getKey();
            InventorySnapshot snapshot = inventorySnapshotRepository
                    .findTopByProductIdAndWarehouseIdOrderBySnapshotDateDescSnapshotIdDesc(
                            key.productId,
                            key.warehouseId
                    )
                    .orElse(null);
            if (snapshot == null) {
                snapshot = new InventorySnapshot();
                snapshot.setProductId(key.productId);
                snapshot.setWarehouseId(key.warehouseId);
                created++;
            } else {
                updated++;
            }
            snapshot.setTotalQuantity(entry.getValue());
            snapshot.setSnapshotDate(today);
            inventorySnapshotRepository.save(snapshot);
        }

        int zeroed = 0;
        List<InventorySnapshotPairView> pairs = inventorySnapshotRepository.findDistinctProductWarehousePairs();
        for (InventorySnapshotPairView pair : pairs) {
            if (pair.getProductId() == null || pair.getWarehouseId() == null) {
                continue;
            }
            ProductWarehouseKey key = new ProductWarehouseKey(pair.getProductId(), pair.getWarehouseId());
            if (totals.containsKey(key)) {
                continue;
            }
            InventorySnapshot snapshot = inventorySnapshotRepository
                    .findTopByProductIdAndWarehouseIdOrderBySnapshotDateDescSnapshotIdDesc(
                            key.productId,
                            key.warehouseId
                    )
                    .orElse(null);
            if (snapshot == null) {
                snapshot = new InventorySnapshot();
                snapshot.setProductId(key.productId);
                snapshot.setWarehouseId(key.warehouseId);
                created++;
            } else {
                updated++;
            }
            snapshot.setTotalQuantity(0);
            snapshot.setSnapshotDate(today);
            inventorySnapshotRepository.save(snapshot);
            zeroed++;
        }

        return new InventorySyncResult(created, updated, zeroed);
    }

    public record InventorySyncResult(int created, int updated, int zeroed) {
    }

    private static final class ProductWarehouseKey {
        private final Long productId;
        private final Long warehouseId;

        private ProductWarehouseKey(Long productId, Long warehouseId) {
            this.productId = productId;
            this.warehouseId = warehouseId;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (o == null || getClass() != o.getClass()) {
                return false;
            }
            ProductWarehouseKey that = (ProductWarehouseKey) o;
            return Objects.equals(productId, that.productId)
                    && Objects.equals(warehouseId, that.warehouseId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(productId, warehouseId);
        }
    }
}
