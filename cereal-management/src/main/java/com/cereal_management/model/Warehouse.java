package com.cereal_management.model;

import jakarta.persistence.*;

@Entity
@Table(name = "WAREHOUSE")
public class Warehouse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "warehouse_id")
    private Long warehouseId;

    @Column(name = "warehouse_name", length = 100)
    private String warehouseName;

    @Column(name = "address", length = 255)
    private String address;

    @Column(name = "condition_type", length = 50)
    private String conditionType;

    @Column(name = "status", length = 20)
    private String status;

    @Column(name = "climate_zone_id")
    private Long climateZoneId;
    // Default Constructor
    public Warehouse() {
    }

    // Full Constructor
    public Warehouse(Long warehouseId, String warehouseName, String address, String conditionType, String status, Long climateZoneId) {
        this.warehouseId = warehouseId;
        this.warehouseName = warehouseName;
        this.address = address;
        this.conditionType = conditionType;
        this.status = status;
        this.climateZoneId = climateZoneId;
    }

    // Getters and Setters
    public Long getWarehouseId() {
        return warehouseId;
    }

    public void setWarehouseId(Long warehouseId) {
        this.warehouseId = warehouseId;
    }

    public String getWarehouseName() {
        return warehouseName;
    }

    public void setWarehouseName(String warehouseName) {
        this.warehouseName = warehouseName;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getConditionType() {
        return conditionType;
    }

    public void setConditionType(String conditionType) {
        this.conditionType = conditionType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Long getClimateZoneId() {
        return climateZoneId;
    }

    public void setClimateZoneId(Long climateZoneId) {
        this.climateZoneId = climateZoneId;
    }
}