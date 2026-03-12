package com.cereal_management.controller;

import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cereal_management.dto.ExportComplianceIssueDTO;
import com.cereal_management.dto.ExportManagementSummaryDTO;
import com.cereal_management.dto.ExportOrderDTO;
import com.cereal_management.dto.ExportWorkflowRequest;
import com.cereal_management.dto.ExportWorkflowResponse;
import com.cereal_management.service.ExportManagementService;
import com.cereal_management.service.ExportOrderQueryService;

import java.util.List;

@RestController
@RequestMapping("/api/exports")
public class ExportApiController {

    private final ExportOrderQueryService exportOrderQueryService;
    private final ExportManagementService exportManagementService;

    public ExportApiController(
            ExportOrderQueryService exportOrderQueryService,
            ExportManagementService exportManagementService
    ) {
        this.exportOrderQueryService = exportOrderQueryService;
        this.exportManagementService = exportManagementService;
    }

    @GetMapping
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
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

    @GetMapping("/management/summary")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public ExportManagementSummaryDTO getManagementSummary() {
        return exportManagementService.getManagementSummary();
    }

    @PostMapping("/{id}/management/run")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public ExportWorkflowResponse runManagementWorkflow(
            @PathVariable("id") Long id,
            @RequestBody ExportWorkflowRequest request
    ) {
        return exportManagementService.runManagementWorkflow(
                id,
                request.getAssigneeUserId(),
                request.getSlaHours()
        );
    }

    @PostMapping("/{id}/management/ship")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public ExportWorkflowResponse markShipped(@PathVariable("id") Long id) {
        return exportManagementService.markShipped(id);
    }

    @GetMapping("/{id}/management/issues")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public List<ExportComplianceIssueDTO> getIssues(@PathVariable("id") Long id) {
        return exportManagementService.getComplianceIssues(id);
    }
}
