package com.cereal_management.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.cereal_management.model.ExportOrder;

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
}
