package com.cereal_management.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportStatus;

public interface ExportOrderService {

    Page<ExportOrder> findExportOrders(String keyword, ExportStatus status, Pageable pageable);

    ExportOrder findById(Long id);

    ExportOrder completeOrder(Long id);
}
