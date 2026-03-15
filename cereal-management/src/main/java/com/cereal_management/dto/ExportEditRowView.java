package com.cereal_management.dto;

public class ExportEditRowView {

    private Long productId;
    private Integer quantity;
    private String category;
    private String origin;
    private String unit;

    public ExportEditRowView() {
    }

    public ExportEditRowView(Long productId, Integer quantity, String category, String origin, String unit) {
        this.productId = productId;
        this.quantity = quantity;
        this.category = category;
        this.origin = origin;
        this.unit = unit;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getOrigin() {
        return origin;
    }

    public void setOrigin(String origin) {
        this.origin = origin;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }
}
