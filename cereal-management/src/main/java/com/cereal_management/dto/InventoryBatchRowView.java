package com.cereal_management.dto;

import java.time.LocalDate;

public interface InventoryBatchRowView {
    Long getWarehouseId();

    String getWarehouseName();

    Long getProductId();

    String getProductCode();

    String getProductName();

    Long getBatchId();

    String getBatchCode();

    Integer getQuantity();

    LocalDate getImportDate();

    LocalDate getExpiryDate();

    Long getLocationId();

    String getUnit();
}
