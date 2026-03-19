package com.cereal_management.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cereal_management.model.StorageLocation;

public interface StorageLocationRepository extends JpaRepository<StorageLocation, Long> {
    Optional<StorageLocation> findFirstByWarehouseIdOrderByLocationIdAsc(Long warehouseId);

    List<StorageLocation> findByWarehouseIdOrderByLocationCodeAsc(Long warehouseId);

    List<StorageLocation> findByWarehouseId(Long warehouseId);

    boolean existsByLocationCodeAndWarehouseId(String locationCode, Long warehouseId);

    Optional<StorageLocation> findByLocationCodeAndWarehouseId(String locationCode, Long warehouseId);

    Optional<StorageLocation> findByLocationCode(String locationCode);

    boolean existsByParentId(Long parentId);
}
