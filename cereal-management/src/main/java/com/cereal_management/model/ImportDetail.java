package com.cereal_management.model;

import java.time.LocalDate;
import jakarta.persistence.*;

@Entity
@Table(name = "IMPORT_DETAIL")
public class ImportDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "import_detail_id")
    private Long importDetailId;

    // ====== FK IMPORT ======
    @ManyToOne
    @JoinColumn(name = "import_id", nullable = false)
    private Import importRecord;

    // ====== FK PRODUCT ======
    @ManyToOne
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    // ====== DATA ======
    @Column(name = "batch_code", length = 50)
    private String batchCode;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    @Column(name = "unit", length = 20)
    private String unit;

    @Column(name = "manufacturing_date")
    private LocalDate manufacturingDate;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(name = "quality", length = 50)
    private String quality;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    // ====== GET / SET ======

    public Long getImportDetailId() {
        return importDetailId;
    }

    public void setImportDetailId(Long importDetailId) {
        this.importDetailId = importDetailId;
    }

    public Import getImportRecord() {
        return importRecord;
    }

    public void setImportRecord(Import importRecord) {
        this.importRecord = importRecord;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public String getBatchCode() {
        return batchCode;
    }

    public void setBatchCode(String batchCode) {
        this.batchCode = batchCode;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public LocalDate getManufacturingDate() {
        return manufacturingDate;
    }

    public void setManufacturingDate(LocalDate manufacturingDate) {
        this.manufacturingDate = manufacturingDate;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    public String getQuality() {
        return quality;
    }

    public void setQuality(String quality) {
        this.quality = quality;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
