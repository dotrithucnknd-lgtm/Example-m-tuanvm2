package com.cereal_management.dto;

import java.time.LocalDateTime;

public interface ProductLastExportView {
    Long getProductId();
    LocalDateTime getLastExportedAt();
}
