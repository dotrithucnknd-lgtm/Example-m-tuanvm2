package com.cereal_management.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cereal_management.dto.ExportManagementSummaryDTO;
import com.cereal_management.dto.ExportOrderDTO;
import com.cereal_management.dto.ExportAssigneeRequest;
import com.cereal_management.dto.ExportHistoryPageDTO;
import com.cereal_management.dto.ExportSyncInfoDTO;
import com.cereal_management.dto.ExportWorkflowRequest;
import com.cereal_management.dto.ExportWorkflowResponse;
import com.cereal_management.dto.InventoryExpiryAlertView;
import com.cereal_management.model.Partner;
import com.cereal_management.model.User;
import com.cereal_management.repository.InventoryBatchRepository;
import com.cereal_management.repository.PartnerRepository;
import com.cereal_management.repository.UserRepository;
import com.cereal_management.service.ExportManagementService;
import com.cereal_management.service.ExportOrderQueryService;

@RestController
@RequestMapping("/api/exports")
public class ExportApiController {

    private final ExportOrderQueryService exportOrderQueryService;
    private final ExportManagementService exportManagementService;
    private final InventoryBatchRepository inventoryBatchRepository;
    private final UserRepository userRepository;
    private final PartnerRepository partnerRepository;

    public ExportApiController(
            ExportOrderQueryService exportOrderQueryService,
            ExportManagementService exportManagementService,
            InventoryBatchRepository inventoryBatchRepository,
            UserRepository userRepository,
            PartnerRepository partnerRepository
    ) {
        this.exportOrderQueryService = exportOrderQueryService;
        this.exportManagementService = exportManagementService;
        this.inventoryBatchRepository = inventoryBatchRepository;
        this.userRepository = userRepository;
        this.partnerRepository = partnerRepository;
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
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF','PARTNER')")
    public ExportManagementSummaryDTO getManagementSummary(Authentication authentication) {
        if (hasRole(authentication, "PARTNER")) {
            return exportManagementService.getManagementSummaryForPartner(resolvePartnerName(authentication));
        }
        return exportManagementService.getManagementSummary();
    }

    @GetMapping("/history")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public ExportHistoryPageDTO getWeeklyHistory(
            @RequestParam(defaultValue = "7") Integer days,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "10") Integer size
    ) {
        return exportManagementService.getRecentHistory(days, page, size);
    }

    @GetMapping("/{id}/sync-info")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public ExportSyncInfoDTO getSyncInfo(@PathVariable("id") Long id) {
        return exportManagementService.getSyncInfo(id);
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public ExportSyncInfoDTO assignAssignee(
            @PathVariable("id") Long id,
            @RequestBody ExportAssigneeRequest request
    ) {
        if (request == null) {
            throw new IllegalArgumentException("Vui lòng nhập ID người xử lý.");
        }
        return exportManagementService.assignAssignee(id, request.getAssigneeUserId());
    }

    @PostMapping("/{id}/assign-self")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public ExportSyncInfoDTO assignSelf(@PathVariable("id") Long id, Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            throw new IllegalArgumentException("Không xác định người dùng hiện tại.");
        }
        Long userId = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng: " + authentication.getName()))
                .getUserId();
        return exportManagementService.assignAssignee(id, userId);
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

    @GetMapping("/alerts/expiry")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public List<InventoryExpiryAlertView> getExpiryAlerts(
            @RequestParam(defaultValue = "30") Integer days,
            @RequestParam(defaultValue = "5") Integer limit
    ) {
        int safeDays = days == null || days <= 0 ? 30 : days;
        int safeLimit = limit == null || limit <= 0 ? 5 : Math.min(limit, 20);
        LocalDate today = LocalDate.now();
        LocalDate cutoff = today.plusDays(safeDays);
        return inventoryBatchRepository.findExpiryAlerts(today, cutoff, safeLimit);
    }

    private boolean hasRole(Authentication authentication, String role) {
        if (authentication == null || role == null || role.isBlank()) {
            return false;
        }
        String normalized = role.trim().toUpperCase(java.util.Locale.ROOT);
        return authentication.getAuthorities().stream().anyMatch(auth -> {
            String value = auth.getAuthority();
            if (value == null) {
                return false;
            }
            String raw = value.trim().toUpperCase(java.util.Locale.ROOT);
            return raw.equals(normalized) || raw.equals("ROLE_" + normalized);
        });
    }

    private String resolvePartnerName(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return null;
        }
        User user = userRepository.findByUsername(authentication.getName()).orElse(null);
        if (user == null || user.getPartnerId() == null) {
            return null;
        }
        return partnerRepository.findById(user.getPartnerId())
                .map(Partner::getPartnerName)
                .orElse(null);
    }
}
