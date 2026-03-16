package com.cereal_management.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.cereal_management.dto.ProductLastExportView;
import com.cereal_management.dto.ProductQuantityView;
import com.cereal_management.model.ExportOrderItem;

/**
 * Repository thao tac dong san pham cua don xuat.
 */
public interface ExportOrderItemRepository extends JpaRepository<ExportOrderItem, Long> {

    /**
     * Lay cac dong san pham theo id don xuat.
     */
    List<ExportOrderItem> findByExportOrderId(Long exportOrderId);

    void deleteByExportOrderId(Long exportOrderId);

    @Query(
            value = """
                    SELECT e.product_id AS productId,
                           COALESCE(SUM(CAST(
                               CASE
                                   WHEN UPPER(p.unit) IN ('BAO','BAG') THEN e.quantity * 10
                                   WHEN UPPER(p.unit) IN ('THUNG','BOX') THEN e.quantity * 100
                                   ELSE e.quantity
                               END AS BIGINT
                           )), 0) AS totalQuantity
                    FROM EXPORT_ORDER_ITEM e
                    INNER JOIN EXPORT_ORDER o ON o.id = e.export_order_id
                    INNER JOIN PRODUCT p ON p.product_id = e.product_id
                    LEFT JOIN WAREHOUSE w ON w.warehouse_id = o.warehouse_id
                        OR (o.warehouse_id IS NULL AND w.warehouse_name = o.warehouse_name)
                    WHERE e.product_id IN (:productIds)
                      AND o.status IN ('APPROVED','READY_TO_SHIP','IN_TRANSIT','COMPLETED')
                      AND (:warehouseId IS NULL OR w.warehouse_id = :warehouseId)
                    GROUP BY e.product_id
                    """,
            nativeQuery = true
    )
    List<ProductQuantityView> findExportedTotalsByProductIds(
            @Param("productIds") List<Long> productIds,
            @Param("warehouseId") Long warehouseId
    );

    @Query(
            value = """
                    SELECT e.product_id AS productId,
                           MAX(o.created_date) AS lastExportedAt
                    FROM EXPORT_ORDER_ITEM e
                    INNER JOIN EXPORT_ORDER o ON o.id = e.export_order_id
                    LEFT JOIN WAREHOUSE w ON w.warehouse_id = o.warehouse_id
                        OR (o.warehouse_id IS NULL AND w.warehouse_name = o.warehouse_name)
                    WHERE e.product_id IN (:productIds)
                      AND o.status IN ('APPROVED','READY_TO_SHIP','IN_TRANSIT','COMPLETED')
                      AND (:warehouseId IS NULL OR w.warehouse_id = :warehouseId)
                    GROUP BY e.product_id
                    """,
            nativeQuery = true
    )
    List<ProductLastExportView> findLatestExportByProductIds(
            @Param("productIds") List<Long> productIds,
            @Param("warehouseId") Long warehouseId
    );

    @Query(
            value = """
                    SELECT COALESCE(SUM(CAST(
                        CASE
                            WHEN UPPER(p.unit) IN ('BAO','BAG') THEN e.quantity * 10
                            WHEN UPPER(p.unit) IN ('THUNG','BOX') THEN e.quantity * 100
                            ELSE e.quantity
                        END AS BIGINT
                    )), 0)
                    FROM EXPORT_ORDER_ITEM e
                    INNER JOIN EXPORT_ORDER o ON o.id = e.export_order_id
                    INNER JOIN PRODUCT p ON p.product_id = e.product_id
                    LEFT JOIN WAREHOUSE w ON w.warehouse_id = o.warehouse_id
                        OR (o.warehouse_id IS NULL AND w.warehouse_name = o.warehouse_name)
                    WHERE e.product_id = :productId
                      AND o.status IN ('APPROVED','READY_TO_SHIP','IN_TRANSIT','COMPLETED')
                      AND (:warehouseId IS NULL OR w.warehouse_id = :warehouseId)
                    """,
            nativeQuery = true
    )
    Long findExportedTotalByProductIdAndWarehouseId(
            @Param("productId") Long productId,
            @Param("warehouseId") Long warehouseId
    );
}
