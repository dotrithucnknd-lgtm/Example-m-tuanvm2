package com.cereal_management.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportStatus;

public interface ExportOrderService {

    /**
     * Lay danh sach don xuat co tim kiem, loc va phan trang.
     */
    Page<ExportOrder> findExportOrders(String keyword, ExportStatus status, Pageable pageable);

    /**
     * Lay chi tiet don xuat theo id.
     */
    ExportOrder findById(Long id);

    /**
     * Duyet don xuat. Chi duyet khi don dang DRAFT.
     */
    ExportOrder approveOrder(Long id);

    /**
     * Hoan tat don xuat. Chi cho phep khi don da APPROVED.
     */
    ExportOrder completeOrder(Long id);
}
