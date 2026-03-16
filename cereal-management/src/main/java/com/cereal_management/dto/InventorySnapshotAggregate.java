package com.cereal_management.dto;

public interface InventorySnapshotAggregate {

    Long getProductId();

    Long getWarehouseId();

    Long getTotalQuantity();
}
