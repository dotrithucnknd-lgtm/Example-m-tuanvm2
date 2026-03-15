package com.cereal_management.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.cereal_management.dto.ExportOrderItemView;
import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportStatus;

import java.util.List;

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
     * Lay danh sach dong san pham trong don xuat.
     */
    List<ExportOrderItemView> findItemsByOrderId(Long id);

    /**
     * Gui don DRAFT cho quy trinh duyet.
     * Neu nguoi gui co quyen manager/admin thi don duoc APPROVED ngay.
     */
    ExportOrder submitForApproval(Long id, boolean canApproveImmediately);

    /**
     * Duyet don xuat. Chi duyet khi don dang DRAFT.
     */
    ExportOrder approveOrder(Long id);

    /**
     * Hoan tat don xuat. Chi cho phep khi don da APPROVED.
     */
    ExportOrder completeOrder(Long id, String completedBy);

    /**
     * Huy don xuat.
     */
    ExportOrder cancelOrder(Long id);
}
