package com.cereal_management.dto;

/**
 * DTO hien thi dong san pham trong trang Export Detail.
 */
public class ExportOrderItemView {

    private String productName;
    private Integer quantity;
    private String unit;

    public ExportOrderItemView(String productName, Integer quantity, String unit) {
        this.productName = productName;
        this.quantity = quantity;
        this.unit = unit;
    }

    public String getProductName() {
        return productName;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public String getUnit() {
        return unit;
    }
}
