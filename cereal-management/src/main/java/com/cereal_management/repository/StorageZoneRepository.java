package com.cereal_management.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.cereal_management.model.StorageZone;

@Repository
public interface StorageZoneRepository extends JpaRepository<StorageZone, Long> {
    Optional<StorageZone> findFirstByWarehouseIdOrderByZoneIdAsc(Long warehouseId);
}
