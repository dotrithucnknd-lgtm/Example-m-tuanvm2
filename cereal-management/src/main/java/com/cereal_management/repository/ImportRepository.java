package com.cereal_management.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.cereal_management.model.Import;

@Repository
public interface ImportRepository extends JpaRepository<Import, Long> {

    /**
     * Find all imports for a specific warehouse
     */
    List<Import> findByWarehouse_WarehouseId(Long warehouseId);

    /**
     * Find imports within a date range
     */
    List<Import> findByImportDateBetween(LocalDate startDate, LocalDate endDate);

    /**
     * Find imports by supplier name
     */
    List<Import> findBySupplierNameContainingIgnoreCase(String supplierName);

    /**
     * Find imports by invoice number
     */
    Import findByInvoiceNumber(String invoiceNumber);

    /**
     * Find imports by zone
     */
    List<Import> findByZone(String zone);

    /**
     * Find imports by zone and shelf
     */
    List<Import> findByZoneAndShelf(String zone, String shelf);

    List<Import> findByStatusAndImportDateBefore(Import.ImportStatus status, LocalDate cutoffDate);

    /**
     * Custom query to find imports by warehouse and date range
     */
    @Query("SELECT i FROM Import i WHERE i.warehouse.warehouseId = :warehouseId AND i.importDate BETWEEN :startDate AND :endDate")
    List<Import> findImportsByWarehouseAndDateRange(
            @Param("warehouseId") Long warehouseId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    @Query("SELECT i FROM Import i LEFT JOIN FETCH i.importDetails WHERE i.importId = :id")
    Optional<Import> findByIdWithDetails(@Param("id") Long id);
}
