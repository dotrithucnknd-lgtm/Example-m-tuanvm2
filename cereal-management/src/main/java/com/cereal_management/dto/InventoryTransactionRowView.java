package com.cereal_management.dto;

import java.time.LocalDateTime;

public interface InventoryTransactionRowView {
    Long getTransactionId();

    LocalDateTime getTransactionDate();

    String getTransactionType();

    Integer getQuantity();

    String getProductCode();

    String getProductName();

    String getBatchCode();

    String getUserFullName();

    String getUsername();
}
