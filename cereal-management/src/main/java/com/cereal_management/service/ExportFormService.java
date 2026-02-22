package com.cereal_management.service;

import java.time.LocalDate;
import java.util.List;

import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.Partner;
import com.cereal_management.model.Product;
import com.cereal_management.model.Warehouse;

public interface ExportFormService {

    /**
     * Sinh mã export để hiển thị trên form.
     */
    String generateExportCode();

    /**
     * Lấy danh sách kho phục vụ dropdown.
     */
    List<Warehouse> getWarehouses();

    /**
     * Lấy danh sách đối tác phục vụ dropdown.
     */
    List<Partner> getPartners();

    /**
     * Lấy danh sách sản phẩm phục vụ dropdown.
     */
    List<Product> getProducts();

    /**
     * Tạo đơn xuất từ form với trạng thái đầu vào.
     */
    ExportOrder createExportOrder(
            String exportCode,
            Long partnerId,
            Long warehouseId,
            LocalDate exportDate,
            List<Long> productIds,
            List<Integer> quantities,
            String createdBy,
            boolean canApproveImmediately
    );
}
