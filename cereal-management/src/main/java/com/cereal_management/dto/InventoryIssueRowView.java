package com.cereal_management.dto;

import java.time.LocalDate;

public interface InventoryIssueRowView {
    Long getBatchId();

    String getBatchCode();

    String getProductCode();

    String getProductName();

    Integer getQuantity();

    String getIssue();

    String getIssueStatus();

    String getLocationCode();

    String getWarehouseName();

    LocalDate getExpiryDate();
}
