package com.cereal_management.repository;

import java.time.LocalDate;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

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
}
