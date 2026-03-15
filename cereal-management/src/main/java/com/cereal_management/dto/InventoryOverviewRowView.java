package com.cereal_management.dto;

import java.time.LocalDate;

public class InventoryOverviewRowView {
    private final Long productId;
    private final String productCode;
    private final String productName;
    private final Long importedQuantity;
    private final Long damagedQuantity;
    private final Long customerQuantity;
    private final Long stockQuantity;
    private final LocalDate importDate;
    private final LocalDate expiryDate;
    private final String alertMessage;

    public InventoryOverviewRowView(
            Long productId,
            String productCode,
            String productName,
            Long importedQuantity,
            Long damagedQuantity,
            Long customerQuantity,
            Long stockQuantity,
            LocalDate importDate,
            LocalDate expiryDate,
            String alertMessage
    ) {
        this.productId = productId;
        this.productCode = productCode;
        this.productName = productName;
        this.importedQuantity = importedQuantity;
        this.damagedQuantity = damagedQuantity;
        this.customerQuantity = customerQuantity;
        this.stockQuantity = stockQuantity;
        this.importDate = importDate;
        this.expiryDate = expiryDate;
        this.alertMessage = alertMessage;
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

    public Long getImportedQuantity() {
        return importedQuantity;
    }

    public Long getDamagedQuantity() {
        return damagedQuantity;
    }

    public Long getCustomerQuantity() {
        return customerQuantity;
    }

    public Long getStockQuantity() {
        return stockQuantity;
    }

    public LocalDate getImportDate() {
        return importDate;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public String getAlertMessage() {
        return alertMessage;
    }
}
