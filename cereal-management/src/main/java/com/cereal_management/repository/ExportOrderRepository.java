package com.cereal_management.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportStatus;

@Repository
public interface ExportOrderRepository extends JpaRepository<ExportOrder, Long>, JpaSpecificationExecutor<ExportOrder> {

    @Query("""
            SELECT AVG(e.totalQuantity)
            FROM ExportOrder e
            WHERE e.createdDate >= :fromDate
    """)
    Double findAverageQuantitySince(@Param("fromDate") LocalDateTime fromDate);

    @Query(
            value = """
                    SELECT COALESCE(SUM(CAST(total_quantity AS BIGINT)), 0)
                    FROM [EXPORT_ORDER]
                    WHERE CAST(created_date AS DATE) = :targetDate
                    """,
            nativeQuery = true
    )
    Long findTotalExportedQuantityByDate(@Param("targetDate") LocalDate targetDate);

    @Query(
            value = """
                    SELECT COALESCE(SUM(CAST(total_quantity AS BIGINT)), 0)
                    FROM [EXPORT_ORDER]
                    WHERE created_date >= :startDateTime
                      AND created_date < :endDateTimeExclusive
                    """,
            nativeQuery = true
    )
    Long findTotalExportedQuantityBetween(
            @Param("startDateTime") LocalDateTime startDateTime,
            @Param("endDateTimeExclusive") LocalDateTime endDateTimeExclusive
    );

    @Query(
            value = """
                    SELECT COALESCE(SUM(CAST(total_quantity AS BIGINT)), 0)
                    FROM [EXPORT_ORDER]
                    WHERE status = 'COMPLETED'
                      AND COALESCE(export_date, CAST(created_date AS DATE)) = :targetDate
                    """,
            nativeQuery = true
    )
    Long findTotalCompletedExportedQuantityByDate(@Param("targetDate") LocalDate targetDate);

    @Query(
            value = """
                    SELECT COALESCE(SUM(CAST(total_quantity AS BIGINT)), 0)
                    FROM [EXPORT_ORDER]
                    WHERE status = 'COMPLETED'
                      AND COALESCE(export_date, CAST(created_date AS DATE)) >= :startDate
                      AND COALESCE(export_date, CAST(created_date AS DATE)) < :endDateExclusive
                    """,
            nativeQuery = true
    )
    Long findTotalCompletedExportedQuantityBetween(
            @Param("startDate") LocalDate startDate,
            @Param("endDateExclusive") LocalDate endDateExclusive
    );

    List<ExportOrder> findTop8ByStatusInOrderByCreatedDateDesc(List<ExportStatus> statuses);

    List<ExportOrder> findTop8ByStatusOrderByCreatedDateDesc(ExportStatus status);

    List<ExportOrder> findTop8ByCreatedDateBetweenOrderByCreatedDateDesc(
            LocalDateTime startDateTime,
            LocalDateTime endDateTimeExclusive
    );

    Page<ExportOrder> findByStatusOrderByCreatedDateDesc(ExportStatus status, Pageable pageable);

    Page<ExportOrder> findByStatusInOrderByCreatedDateDesc(List<ExportStatus> statuses, Pageable pageable);

    Page<ExportOrder> findByCreatedDateBetweenOrderByCreatedDateDesc(
            LocalDateTime startDateTime,
            LocalDateTime endDateTimeExclusive,
            Pageable pageable
    );

    List<ExportOrder> findByStatusAndWarehouseId(ExportStatus status, Long warehouseId);

    List<ExportOrder> findByPartnerNameIgnoreCase(String partnerName);
}
