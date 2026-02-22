package com.cereal_management.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cereal_management.model.ExportOrderItem;

public interface ExportOrderItemRepository extends JpaRepository<ExportOrderItem, Long> {

    List<ExportOrderItem> findByExportOrderId(Long exportOrderId);
}
