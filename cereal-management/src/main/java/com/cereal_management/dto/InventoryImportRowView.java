package com.cereal_management.dto;

import java.time.LocalDate;

public class InventoryImportRowView {
    private final Long productId;
    private final String productCode;
    private final String productName;
    private final Long totalImported;
    private final LocalDate latestImportDate;
    private final LocalDate nearestExpiryDate;

    public InventoryImportRowView(
            Long productId,
            String productCode,
            String productName,
            Long totalImported,
            LocalDate latestImportDate,
            LocalDate nearestExpiryDate
    ) {
        this.productId = productId;
        this.productCode = productCode;
        this.productName = productName;
        this.totalImported = totalImported;
        this.latestImportDate = latestImportDate;
        this.nearestExpiryDate = nearestExpiryDate;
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

    public Long getTotalImported() {
        return totalImported;
    }

    public LocalDate getLatestImportDate() {
        return latestImportDate;
    }

    public LocalDate getNearestExpiryDate() {
        return nearestExpiryDate;
    }
}
