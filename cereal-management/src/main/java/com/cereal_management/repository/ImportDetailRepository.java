package com.cereal_management.repository;

import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.cereal_management.dto.InventoryImportRowView;
import com.cereal_management.model.ImportDetail;

@Repository
public interface ImportDetailRepository
        extends JpaRepository<ImportDetail, Long> {

    @Query(
            value = """
                    SELECT AVG(CAST(total_qty AS FLOAT))
                    FROM (
                        SELECT SUM(CAST(d.quantity AS BIGINT)) AS total_qty
                        FROM IMPORT_DETAIL d
                        INNER JOIN IMPORT_ORDER i ON i.import_id = d.import_id
                        WHERE i.import_date >= :fromDate
                        GROUP BY d.import_id
                    ) q
                    """,
            nativeQuery = true
    )
    Double findAverageImportQuantitySince(@Param("fromDate") LocalDate fromDate);

    @Query(
            value = """
                    SELECT COALESCE(SUM(CAST(d.quantity AS BIGINT)), 0)
                    FROM IMPORT_DETAIL d
                    INNER JOIN IMPORT_ORDER i ON i.import_id = d.import_id
                    WHERE i.import_date = :targetDate
                    """,
            nativeQuery = true
    )
    Long findTotalImportedQuantityByDate(@Param("targetDate") LocalDate targetDate);

    @Query(
            value = """
                    SELECT COALESCE(SUM(CAST(d.quantity AS BIGINT)), 0)
                    FROM IMPORT_DETAIL d
                    INNER JOIN IMPORT_ORDER i ON i.import_id = d.import_id
                    WHERE i.import_date >= :startDate AND i.import_date < :endDateExclusive
                    """,
            nativeQuery = true
    )
    Long findTotalImportedQuantityBetween(
            @Param("startDate") LocalDate startDate,
            @Param("endDateExclusive") LocalDate endDateExclusive
    );

    @Query(
            value = """
                    SELECT COALESCE(SUM(CAST(d.quantity AS BIGINT)), 0)
                    FROM IMPORT_DETAIL d
                    INNER JOIN IMPORT_ORDER i ON i.import_id = d.import_id
                    WHERE i.status = 'COMPLETED'
                      AND COALESCE(i.receive_date, i.import_date) = :targetDate
                    """,
            nativeQuery = true
    )
    Long findTotalCompletedImportedQuantityByDate(@Param("targetDate") LocalDate targetDate);

    @Query(
            value = """
                    SELECT COALESCE(SUM(CAST(d.quantity AS BIGINT)), 0)
                    FROM IMPORT_DETAIL d
                    INNER JOIN IMPORT_ORDER i ON i.import_id = d.import_id
                    WHERE i.status = 'COMPLETED'
                      AND COALESCE(i.receive_date, i.import_date) >= :startDate
                      AND COALESCE(i.receive_date, i.import_date) < :endDateExclusive
                    """,
            nativeQuery = true
    )
    Long findTotalCompletedImportedQuantityBetween(
            @Param("startDate") LocalDate startDate,
            @Param("endDateExclusive") LocalDate endDateExclusive
    );

    @Query("""
            SELECT new com.cereal_management.dto.InventoryImportRowView(
                p.productId,
                p.productCode,
                p.productName,
                COALESCE(SUM(d.quantity), 0),
                MAX(i.importDate),
                MIN(d.expiryDate)
            )
            FROM ImportDetail d
            JOIN d.importRecord i
            JOIN d.product p
            WHERE (:search IS NULL OR :search = ''
                   OR LOWER(p.productCode) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(p.productName) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:category IS NULL OR :category = '' OR p.category = :category)
              AND (:status IS NULL OR :status = '' OR p.status = :status)
              AND (:supplierName IS NULL OR :supplierName = ''
                   OR LOWER(i.supplierName) LIKE LOWER(CONCAT('%', :supplierName, '%')))
              AND (:warehouseId IS NULL OR i.warehouse.warehouseId = :warehouseId)
              AND (:startDate IS NULL OR i.importDate >= :startDate)
              AND (:endDate IS NULL OR i.importDate <= :endDate)
            GROUP BY p.productId, p.productCode, p.productName
            """)
    Page<InventoryImportRowView> searchInventoryImportOverview(
            @Param("search") String search,
            @Param("category") String category,
            @Param("status") String status,
            @Param("supplierName") String supplierName,
            @Param("warehouseId") Long warehouseId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            Pageable pageable
    );

    @Query(
            value = """
                    SELECT COALESCE(SUM(CAST(d.quantity AS BIGINT)), 0)
                    FROM IMPORT_DETAIL d
                    INNER JOIN IMPORT_ORDER i ON i.import_id = d.import_id
                    WHERE d.product_id = :productId
                      AND (:warehouseId IS NULL OR i.warehouse_id = :warehouseId)
                    """,
            nativeQuery = true
    )
    Long findTotalImportedByProductIdAndWarehouseId(
            @Param("productId") Long productId,
            @Param("warehouseId") Long warehouseId
    );
}
