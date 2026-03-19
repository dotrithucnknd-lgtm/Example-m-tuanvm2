package com.cereal_management.dto;

import java.time.LocalDate;

public interface LocationInventoryView {
    String getProductName();

    String getBatchCode();

    Integer getQuantity();

    LocalDate getExpiryDate();
}
