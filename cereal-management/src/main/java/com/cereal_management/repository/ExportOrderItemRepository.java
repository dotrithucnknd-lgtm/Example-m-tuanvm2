package com.cereal_management.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cereal_management.model.ExportOrderItem;

/**
 * Repository thao tac dong san pham cua don xuat.
 */
public interface ExportOrderItemRepository extends JpaRepository<ExportOrderItem, Long> {

    /**
     * Lay cac dong san pham theo id don xuat.
     */
    List<ExportOrderItem> findByExportOrderId(Long exportOrderId);
}
