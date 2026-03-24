package com.cereal_management.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cereal_management.dto.InventoryBatchRowView;
import com.cereal_management.dto.InventoryExpiryAlertView;
import com.cereal_management.dto.InventorySnapshotAggregate;
import com.cereal_management.dto.InventoryIssueRowView;
import com.cereal_management.dto.LocationInventoryView;
import com.cereal_management.model.InventoryBatch;

public interface InventoryBatchRepository extends JpaRepository<InventoryBatch, Long> {

    @Query(
            value = """
                    SELECT b.*
                    FROM INVENTORY_BATCH b
                    INNER JOIN STORAGE_LOCATION l ON l.location_id = b.location_id
                    WHERE b.product_id = :productId
                      AND l.warehouse_id = :warehouseId
                      AND (b.quantity - COALESCE(b.reserved_quantity, 0)) > 0
                    ORDER BY CASE WHEN b.expiry_date IS NULL THEN 1 ELSE 0 END,
                             b.expiry_date ASC,
                             b.import_date ASC,
                             b.batch_id ASC
                    """,
            nativeQuery = true
    )
    List<InventoryBatch> findFefoBatches(
            @Param("productId") Long productId,
            @Param("warehouseId") Long warehouseId
    );

    @Query(
            value = """
                    SELECT COALESCE(SUM(b.quantity), 0)
                    FROM INVENTORY_BATCH b
                    INNER JOIN STORAGE_LOCATION l ON l.location_id = b.location_id
                    WHERE b.product_id = :productId
                      AND l.warehouse_id = :warehouseId
                    """,
            nativeQuery = true
    )
    Long sumQuantityByProductIdAndWarehouseId(
            @Param("productId") Long productId,
            @Param("warehouseId") Long warehouseId
    );

    @Query(
            value = """
                    SELECT w.warehouse_id AS warehouseId,
                           w.warehouse_name AS warehouseName,
                           p.product_id AS productId,
                           p.product_code AS productCode,
                           p.product_name AS productName,
                           b.batch_id AS batchId,
                           b.batch_code AS batchCode,
                           b.quantity AS quantity,
                           b.import_date AS importDate,
                           b.expiry_date AS expiryDate,
                           b.location_id AS locationId,
                           p.unit AS unit
                    FROM INVENTORY_BATCH b
                    INNER JOIN STORAGE_LOCATION l ON l.location_id = b.location_id
                    INNER JOIN WAREHOUSE w ON w.warehouse_id = l.warehouse_id
                    INNER JOIN PRODUCT p ON p.product_id = b.product_id
                    WHERE b.quantity > 0
                      AND (:warehouseId IS NULL OR w.warehouse_id = :warehouseId)
                      AND (:search IS NULL OR :search = ''
                           OR LOWER(p.product_name) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(p.product_code) LIKE LOWER(CONCAT('%', :search, '%')))
                      AND (:category IS NULL OR :category = '' OR p.category = :category)
                      AND (:status IS NULL OR :status = '' OR p.status = :status)
                      AND (:dateFrom IS NULL OR b.import_date >= :dateFrom)
                      AND (:dateTo IS NULL OR b.import_date <= :dateTo)
                    """,
            countQuery = """
                    SELECT COUNT(1)
                    FROM INVENTORY_BATCH b
                    INNER JOIN STORAGE_LOCATION l ON l.location_id = b.location_id
                    INNER JOIN WAREHOUSE w ON w.warehouse_id = l.warehouse_id
                    INNER JOIN PRODUCT p ON p.product_id = b.product_id
                    WHERE b.quantity > 0
                      AND (:warehouseId IS NULL OR w.warehouse_id = :warehouseId)
                      AND (:search IS NULL OR :search = ''
                           OR LOWER(p.product_name) LIKE LOWER(CONCAT('%', :search, '%'))
                           OR LOWER(p.product_code) LIKE LOWER(CONCAT('%', :search, '%')))
                      AND (:category IS NULL OR :category = '' OR p.category = :category)
                      AND (:status IS NULL OR :status = '' OR p.status = :status)
                      AND (:dateFrom IS NULL OR b.import_date >= :dateFrom)
                      AND (:dateTo IS NULL OR b.import_date <= :dateTo)
                    """,
            nativeQuery = true
    )
    Page<InventoryBatchRowView> searchInventoryBatches(
            @Param("search") String search,
            @Param("category") String category,
            @Param("status") String status,
            @Param("warehouseId") Long warehouseId,
            @Param("dateFrom") java.time.LocalDate dateFrom,
            @Param("dateTo") java.time.LocalDate dateTo,
            Pageable pageable
    );

    @Query(
            value = """
                    SELECT b.batch_id AS batchId,
                           b.batch_code AS batchCode,
                           p.product_code AS productCode,
                           p.product_name AS productName,
                           b.quantity AS quantity,
                           CASE
                               WHEN (b.issue IS NULL OR b.issue = '')
                                   AND b.expiry_date IS NOT NULL
                                   AND b.expiry_date < :today
                                   THEN 'Expired'
                               ELSE b.issue
                           END AS issue,
                           b.issue_status AS issueStatus,
                           l.location_code AS locationCode,
                           w.warehouse_name AS warehouseName,
                           b.expiry_date AS expiryDate
                    FROM INVENTORY_BATCH b
                    INNER JOIN PRODUCT p ON p.product_id = b.product_id
                    INNER JOIN STORAGE_LOCATION l ON l.location_id = b.location_id
                    INNER JOIN WAREHOUSE w ON w.warehouse_id = l.warehouse_id
                    WHERE b.quantity > 0
                      AND ((b.expiry_date IS NOT NULL AND b.expiry_date < :today)
                           OR (b.issue IS NOT NULL AND b.issue <> ''))
                    ORDER BY CASE WHEN b.expiry_date IS NULL THEN 1 ELSE 0 END,
                             b.expiry_date ASC,
                             b.batch_id ASC
                    """,
            countQuery = """
                    SELECT COUNT(1)
                    FROM INVENTORY_BATCH b
                    INNER JOIN PRODUCT p ON p.product_id = b.product_id
                    INNER JOIN STORAGE_LOCATION l ON l.location_id = b.location_id
                    INNER JOIN WAREHOUSE w ON w.warehouse_id = l.warehouse_id
                    WHERE b.quantity > 0
                      AND ((b.expiry_date IS NOT NULL AND b.expiry_date < :today)
                           OR (b.issue IS NOT NULL AND b.issue <> ''))
                    """,
            nativeQuery = true
    )
    Page<InventoryIssueRowView> findIssueBatches(
            @Param("today") java.time.LocalDate today,
            Pageable pageable
    );

    @Query(
            value = """
                    SELECT b.product_id AS productId,
                           l.warehouse_id AS warehouseId,
                           COALESCE(SUM(b.quantity), 0) AS totalQuantity
                    FROM INVENTORY_BATCH b
                    INNER JOIN STORAGE_LOCATION l ON l.location_id = b.location_id
                    GROUP BY b.product_id, l.warehouse_id
                    """,
            nativeQuery = true
    )
    List<InventorySnapshotAggregate> aggregateQuantityByProductAndWarehouse();

    @Query(
            value = """
                    SELECT TOP (:limit)
                           w.warehouse_name AS warehouseName,
                           p.product_code AS productCode,
                           p.product_name AS productName,
                           b.batch_code AS batchCode,
                           b.quantity AS quantity,
                           b.expiry_date AS expiryDate
                    FROM INVENTORY_BATCH b
                    INNER JOIN STORAGE_LOCATION l ON l.location_id = b.location_id
                    INNER JOIN WAREHOUSE w ON w.warehouse_id = l.warehouse_id
                    INNER JOIN PRODUCT p ON p.product_id = b.product_id
                    WHERE b.quantity > 0
                      AND b.expiry_date IS NOT NULL
                      AND b.expiry_date >= :today
                      AND b.expiry_date <= :cutoff
                    ORDER BY b.expiry_date ASC
                    """,
            nativeQuery = true
    )
    List<InventoryExpiryAlertView> findExpiryAlerts(
            @Param("today") java.time.LocalDate today,
            @Param("cutoff") java.time.LocalDate cutoff,
            @Param("limit") int limit
    );

    @Query(
            value = """
                    SELECT p.product_name AS productName,
                           b.batch_code AS batchCode,
                           b.quantity AS quantity,
                           b.expiry_date AS expiryDate
                    FROM INVENTORY_BATCH b
                    INNER JOIN PRODUCT p ON p.product_id = b.product_id
                    WHERE b.quantity > 0
                      AND b.location_id IN (:locationIds)
                    ORDER BY p.product_name ASC, b.batch_code ASC
                    """,
            nativeQuery = true
    )
    List<LocationInventoryView> findInventoryByLocationIds(@Param("locationIds") List<Long> locationIds);
}
