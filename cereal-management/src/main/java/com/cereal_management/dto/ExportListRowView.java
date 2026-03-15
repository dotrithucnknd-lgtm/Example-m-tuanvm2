package com.cereal_management.dto;

import java.time.LocalDateTime;

import com.cereal_management.model.ExportStatus;

public class ExportListRowView {

    private Long id;
    private String exportCode;
    private String partnerName;
    private String warehouseName;
    private Integer totalQuantity;
    private ExportStatus status;
    private LocalDateTime createdDate;
    private String createdBy;
    private String destinationCountry;
    private String riskLevel;
    private String exceptionReason;
    private String nextAction;
    private boolean missingDoc;
    private boolean overdueSla;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getExportCode() {
        return exportCode;
    }

    public void setExportCode(String exportCode) {
        this.exportCode = exportCode;
    }

    public String getPartnerName() {
        return partnerName;
    }

    public void setPartnerName(String partnerName) {
        this.partnerName = partnerName;
    }

    public String getWarehouseName() {
        return warehouseName;
    }

    public void setWarehouseName(String warehouseName) {
        this.warehouseName = warehouseName;
    }

    public Integer getTotalQuantity() {
        return totalQuantity;
    }

    public void setTotalQuantity(Integer totalQuantity) {
        this.totalQuantity = totalQuantity;
    }

    public ExportStatus getStatus() {
        return status;
    }

    public void setStatus(ExportStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public String getDestinationCountry() {
        return destinationCountry;
    }

    public void setDestinationCountry(String destinationCountry) {
        this.destinationCountry = destinationCountry;
    }

    public String getRiskLevel() {
        return riskLevel;
    }

    public void setRiskLevel(String riskLevel) {
        this.riskLevel = riskLevel;
    }

    public String getExceptionReason() {
        return exceptionReason;
    }

    public void setExceptionReason(String exceptionReason) {
        this.exceptionReason = exceptionReason;
    }

    public String getNextAction() {
        return nextAction;
    }

    public void setNextAction(String nextAction) {
        this.nextAction = nextAction;
    }

    public boolean isMissingDoc() {
        return missingDoc;
    }

    public void setMissingDoc(boolean missingDoc) {
        this.missingDoc = missingDoc;
    }

    public boolean isOverdueSla() {
        return overdueSla;
    }

    public void setOverdueSla(boolean overdueSla) {
        this.overdueSla = overdueSla;
    }
}

