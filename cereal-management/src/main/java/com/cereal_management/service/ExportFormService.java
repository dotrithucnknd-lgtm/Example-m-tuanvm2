package com.cereal_management.service;

import java.time.LocalDate;
import java.util.List;

import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportStatus;
import com.cereal_management.model.Partner;
import com.cereal_management.model.Product;
import com.cereal_management.model.Warehouse;

public interface ExportFormService {

    /**
     * Sinh ma export de hien thi tren form.
     */
    String generateExportCode();

    /**
     * Lay danh sach kho cho dropdown.
     */
    List<Warehouse> getWarehouses();

    /**
     * Lay danh sach doi tac cho dropdown.
     */
    List<Partner> getPartners();

    /**
     * Lay danh sach san pham cho dropdown.
     */
    List<Product> getProducts();

    /**
     * Chuan hoa tong so luong theo quy doi don vi (kg/bao/thung).
     */
    int calculateNormalizedTotal(List<Long> productIds, List<Integer> quantities);

    /**
     * Tao don xuat tu form.
     */
    ExportOrder createExportOrder(
            String exportCode,
            Long partnerId,
            Long warehouseId,
            LocalDate exportDate,
            String destinationCountry,
            String transportMode,
            String incoterm,
            List<Long> productIds,
            List<Integer> quantities,
            ExportStatus initialStatus,
            String createdBy
    );

    /**
     * Cap nhat don xuat o trang thai nhap.
     */
    ExportOrder updateExportOrder(
            Long orderId,
            Long partnerId,
            Long warehouseId,
            LocalDate exportDate,
            String destinationCountry,
            String transportMode,
            String incoterm,
            List<Long> productIds,
            List<Integer> quantities,
            ExportStatus nextStatus
    );
}
