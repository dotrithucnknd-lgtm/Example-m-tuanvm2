package com.cereal_management.mapper;

import org.springframework.stereotype.Component;

import com.cereal_management.dto.ExportOrderDTO;
import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportStatus;

@Component
public class ExportOrderMapper {

    public ExportOrderDTO toDto(ExportOrder exportOrder) {
        ExportOrderDTO dto = new ExportOrderDTO();
        dto.setId(exportOrder.getId());
        dto.setExportCode(exportOrder.getExportCode());
        dto.setWarehouse(exportOrder.getWarehouseName());
        dto.setPartner(exportOrder.getPartnerName());
        dto.setStatus(exportOrder.getStatus());
        dto.setCreatedDate(exportOrder.getCreatedDate());
        dto.setCreatedBy(exportOrder.getCreatedBy());
        dto.setReadOnly(
                ExportStatus.APPROVED == exportOrder.getStatus()
                        || ExportStatus.PENDING_IMPORT == exportOrder.getStatus()
                        || ExportStatus.COMPLETED == exportOrder.getStatus()
                        || ExportStatus.CANCELLED == exportOrder.getStatus()
        );
        return dto;
    }
}
