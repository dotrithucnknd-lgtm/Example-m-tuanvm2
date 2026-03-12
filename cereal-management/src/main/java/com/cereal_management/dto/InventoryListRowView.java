package com.cereal_management.dto;

import java.time.LocalDate;

public class InventoryListRowView {
    private final Long productId;
    private final String productCode;
    private final String productName;
    private final String category;
    private final String unit;
    private final String origin;
    private final String status;
    private final Long totalQuantity;
    private final LocalDate snapshotDate;

    public InventoryListRowView(
            Long productId,
            String productCode,
            String productName,
            String category,
            String unit,
            String origin,
            String status,
            Long totalQuantity,
            LocalDate snapshotDate
    ) {
        this.productId = productId;
        this.productCode = productCode;
        this.productName = productName;
        this.category = category;
        this.unit = unit;
        this.origin = origin;
        this.status = status;
        this.totalQuantity = totalQuantity;
        this.snapshotDate = snapshotDate;
    }

    public Long getProductId() {
        return productId;
    }

    public String getProductCode() {
        return productCode;
    }

    public String getProductName() {
        return productName;
    }

    public String getCategory() {
        return category;
    }

    public String getUnit() {
        return unit;
    }

    public String getOrigin() {
        return origin;
    }

    public String getStatus() {
        return status;
    }

    public Long getTotalQuantity() {
        return totalQuantity;
    }

    public LocalDate getSnapshotDate() {
        return snapshotDate;
    }
}
