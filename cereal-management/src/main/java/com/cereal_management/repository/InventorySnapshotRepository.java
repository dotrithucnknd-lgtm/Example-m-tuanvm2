package com.cereal_management.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cereal_management.model.InventorySnapshot;

public interface InventorySnapshotRepository extends JpaRepository<InventorySnapshot, Long> {

    Optional<InventorySnapshot> findTopByProductIdAndWarehouseIdOrderBySnapshotDateDescSnapshotIdDesc(
            Long productId,
            Long warehouseId
    );
}
