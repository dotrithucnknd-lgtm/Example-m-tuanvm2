package com.cereal_management.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cereal_management.model.StorageLocation;

public interface StorageLocationRepository extends JpaRepository<StorageLocation, Long> {
    Optional<StorageLocation> findFirstByWarehouseIdOrderByLocationIdAsc(Long warehouseId);

    List<StorageLocation> findByWarehouseIdOrderByLocationCodeAsc(Long warehouseId);

    List<StorageLocation> findByWarehouseId(Long warehouseId);

    boolean existsByLocationCodeAndWarehouseId(String locationCode, Long warehouseId);

    Optional<StorageLocation> findByLocationCodeAndWarehouseId(String locationCode, Long warehouseId);

    Optional<StorageLocation> findByLocationCode(String locationCode);

    boolean existsByParentId(Long parentId);

    @Query("SELECT l.locationCode FROM StorageLocation l WHERE l.warehouseId = :warehouseId")
    List<String> findLocationCodesByWarehouseId(@Param("warehouseId") Long warehouseId);

    @Query(
            value = """
                    SELECT TOP 1 l.*
                    FROM STORAGE_LOCATION l
                    LEFT JOIN (
                        SELECT location_id, SUM(COALESCE(quantity, 0)) AS total_qty
                        FROM INVENTORY_BATCH
                        GROUP BY location_id
                    ) b ON b.location_id = l.location_id
                    WHERE l.warehouse_id = :warehouseId
                      AND (l.status IS NULL OR l.status = 'ACTIVE')
                      AND (b.total_qty IS NULL OR b.total_qty <= 0)
                      AND NOT EXISTS (
                          SELECT 1 FROM STORAGE_LOCATION c WHERE c.parent_id = l.location_id
                      )
                    ORDER BY l.location_id ASC
                    """,
            nativeQuery = true
    )
    Optional<StorageLocation> findFirstEmptyLeafLocation(@Param("warehouseId") Long warehouseId);
}
