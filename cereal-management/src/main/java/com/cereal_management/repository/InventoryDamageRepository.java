package com.cereal_management.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.cereal_management.model.InventoryDamage;

@Repository
public interface InventoryDamageRepository extends JpaRepository<InventoryDamage, Long> {
    Optional<InventoryDamage> findByProductIdAndWarehouseId(Long productId, Long warehouseId);

    List<InventoryDamage> findByProductIdInAndWarehouseId(List<Long> productIds, Long warehouseId);
}
