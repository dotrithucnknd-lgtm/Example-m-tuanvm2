package com.cereal_management.controller;

import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cereal_management.dto.ExportOrderDTO;
import com.cereal_management.service.ExportOrderQueryService;

@RestController
@RequestMapping("/api/exports")
public class ExportApiController {

    private final ExportOrderQueryService exportOrderQueryService;

    public ExportApiController(ExportOrderQueryService exportOrderQueryService) {
        this.exportOrderQueryService = exportOrderQueryService;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','ROLE_WAREHOUSE_MANAGER','ADMIN','WAREHOUSE_MANAGER')")
    public Page<ExportOrderDTO> getExports(
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "createdDate") String sortField,
            @RequestParam(defaultValue = "desc") String sortDirection
    ) {
        return exportOrderQueryService.getExportOrders(
                page,
                size,
                search,
                status,
                sortField,
                sortDirection
        );
    }
}
