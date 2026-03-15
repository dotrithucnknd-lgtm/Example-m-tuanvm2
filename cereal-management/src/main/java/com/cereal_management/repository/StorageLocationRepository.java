package com.cereal_management.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cereal_management.model.StorageLocation;

public interface StorageLocationRepository extends JpaRepository<StorageLocation, Long> {
    Optional<StorageLocation> findFirstByWarehouseIdOrderByLocationIdAsc(Long warehouseId);
}
