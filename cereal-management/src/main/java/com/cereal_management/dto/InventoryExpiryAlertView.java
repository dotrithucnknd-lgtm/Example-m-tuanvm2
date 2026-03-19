package com.cereal_management.dto;

import java.time.LocalDate;

public interface InventoryExpiryAlertView {
    String getWarehouseName();

    String getProductCode();

    String getProductName();

    String getBatchCode();

    Integer getQuantity();

    LocalDate getExpiryDate();
}
