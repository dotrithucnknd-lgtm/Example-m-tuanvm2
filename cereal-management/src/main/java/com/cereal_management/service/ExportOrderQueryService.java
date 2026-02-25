package com.cereal_management.service;

import org.springframework.data.domain.Page;

import com.cereal_management.dto.ExportOrderDTO;

public interface ExportOrderQueryService {

    Page<ExportOrderDTO> getExportOrders(
            Integer page,
            Integer size,
            String search,
            String status,
            String sortField,
            String sortDirection
    );
}
