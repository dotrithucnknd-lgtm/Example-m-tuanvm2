package com.cereal_management.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cereal_management.model.InventorySnapshot;

/**
 * Repository thao tac du lieu ton kho snapshot.
 */
public interface InventorySnapshotRepository extends JpaRepository<InventorySnapshot, Long> {

    /**
     * Lay snapshot moi nhat theo san pham va kho.
     */
    Optional<InventorySnapshot> findTopByProductIdAndWarehouseIdOrderBySnapshotDateDescSnapshotIdDesc(
            Long productId,
            Long warehouseId
    );
}
