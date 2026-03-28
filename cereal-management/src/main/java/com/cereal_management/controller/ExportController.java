package com.cereal_management.controller;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cereal_management.dto.ExportEditRowView;
import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportStatus;
import com.cereal_management.model.ExportOrderItem;
import com.cereal_management.model.Partner;
import com.cereal_management.model.Product;
import com.cereal_management.model.User;
import com.cereal_management.model.Warehouse;
import com.cereal_management.repository.ExportOrderItemRepository;
import com.cereal_management.repository.PartnerRepository;
import com.cereal_management.repository.ProductRepository;
import com.cereal_management.repository.UserRepository;
import com.cereal_management.repository.WarehouseRepository;
import com.cereal_management.service.AuditLogService;
import com.cereal_management.service.ExportFormService;
import com.cereal_management.service.ExportManagementService;
import com.cereal_management.service.ExportOrderService;
import com.cereal_management.service.InventoryReservationService;
import com.cereal_management.service.NotificationService;
import com.cereal_management.service.TransactionAnomalyService;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Dieu huong cac man hinh lien quan den tao va quan ly don xuat.
 * Tap trung vao viec hien thi form, luu ban nhap, gui duyet va dong bo workflow.
 */
@Controller
@RequestMapping("/export")
public class ExportController {

    private final ExportFormService exportFormService;
    private final ExportOrderService exportOrderService;
    private final ExportOrderItemRepository exportOrderItemRepository;
    private final PartnerRepository partnerRepository;
    private final UserRepository userRepository;
    private final WarehouseRepository warehouseRepository;
    private final ProductRepository productRepository;
    private final InventoryReservationService inventoryReservationService;
    private final AuditLogService auditLogService;
    private final TransactionAnomalyService transactionAnomalyService;
    private final NotificationService notificationService;
    private final ExportManagementService exportManagementService;

    public ExportController(
            ExportFormService exportFormService,
            ExportOrderService exportOrderService,
            ExportOrderItemRepository exportOrderItemRepository,
            PartnerRepository partnerRepository,
            UserRepository userRepository,
            WarehouseRepository warehouseRepository,
            ProductRepository productRepository,
            InventoryReservationService inventoryReservationService,
            AuditLogService auditLogService,
            TransactionAnomalyService transactionAnomalyService,
            NotificationService notificationService,
            ExportManagementService exportManagementService
    ) {
        this.exportFormService = exportFormService;
        this.exportOrderService = exportOrderService;
        this.exportOrderItemRepository = exportOrderItemRepository;
        this.partnerRepository = partnerRepository;
        this.userRepository = userRepository;
        this.warehouseRepository = warehouseRepository;
        this.productRepository = productRepository;
        this.inventoryReservationService = inventoryReservationService;
        this.auditLogService = auditLogService;
        this.transactionAnomalyService = transactionAnomalyService;
        this.notificationService = notificationService;
        this.exportManagementService = exportManagementService;
    }

    /**
     * Mo trang tong quan quan ly don xuat (dashboard).
     *
     * @param model model de gan du lieu tong hop va nhan trang thai
     * @return view export-management
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF','PARTNER')")
    public String exportManagement(Model model, Authentication authentication) {
        boolean isPartner = hasRole(authentication, "PARTNER");
        if (isPartner) {
            model.addAttribute("summary", exportManagementService.getManagementSummaryForPartner(resolvePartnerName(authentication)));
        } else {
            model.addAttribute("summary", exportManagementService.getManagementSummary());
        }
        model.addAttribute("statusLabels", buildStatusLabels());
        model.addAttribute("isPartner", isPartner);
        return "export-management";
    }

    /**
     * Mo trang dong bo workflow xuat hang (quan ly kho).
     *
     * @return view export-sync
     */
    @GetMapping("/sync")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String exportWorkflowSync() {
        return "export-sync";
    }

    /**
     * Mo trang tao don xuat moi.
     *
     * @param model model de day du lieu danh muc (kho, doi tac, san pham...)
     * @return view export-form
     */
    @GetMapping("/create")
    @PreAuthorize("hasRole('PARTNER')")
    public String showExportForm(Model model) {
        populateFormData(model);
        return "export-form";
    }

    /**
     * Mo form chinh sua don xuat (chi ap dung cho trang thai DRAFT).
     *
     * @param id id don xuat
     * @param model model de nap du lieu chi tiet don
     * @param redirectAttributes thong bao loi neu khong hop le
     * @return view export-form hoac redirect
     */
    @GetMapping("/{id}/edit")
    @PreAuthorize("hasRole('PARTNER')")
    public String editExportForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        ExportOrder order = exportOrderService.findById(id);
        if (order == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy đơn xuất để chỉnh sửa.");
            return "redirect:/exports";
        }
        if (order.getStatus() != ExportStatus.DRAFT) {
            redirectAttributes.addFlashAttribute("errorMessage", "Chỉ đơn Bản nháp mới được chỉnh sửa.");
            return "redirect:/exports/" + id;
        }

        populateFormData(model);
        model.addAttribute("editMode", true);
        model.addAttribute("exportOrder", order);
        model.addAttribute("exportCode", order.getExportCode());
        model.addAttribute("defaultStatus", "Bản nháp (DRAFT)");

        Long selectedPartnerId = partnerRepository.findByPartnerName(order.getPartnerName())
                .map(Partner::getPartnerId)
                .orElse(null);
        Long selectedWarehouseId = order.getWarehouseId();
        if (selectedWarehouseId == null) {
            selectedWarehouseId = warehouseRepository.findByWarehouseName(order.getWarehouseName())
                    .map(Warehouse::getWarehouseId)
                    .orElse(null);
        }
        model.addAttribute("selectedPartnerId", selectedPartnerId);
        model.addAttribute("selectedWarehouseId", selectedWarehouseId);

        List<ExportOrderItem> items = exportOrderItemRepository.findByExportOrderId(id);
        List<Long> productIds = items.stream().map(ExportOrderItem::getProductId).toList();
        java.util.Map<Long, Product> productMap = productRepository.findAllById(productIds).stream()
                .collect(java.util.stream.Collectors.toMap(Product::getProductId, p -> p));

        List<ExportEditRowView> editItems = items.stream()
                .map(item -> {
                    Product product = productMap.get(item.getProductId());
                    return new ExportEditRowView(
                            item.getProductId(),
                            item.getQuantity(),
                            product == null ? null : product.getCategory(),
                            product == null ? null : product.getOrigin(),
                            product == null ? null : product.getUnit()
                    );
                })
                .toList();
        model.addAttribute("editItems", editItems);
        return "export-form";
    }

    /**
     * Luu don o trang thai nhap (DRAFT).
     *
     * @return redirect ve trang quan ly hoac form tuy role
     */
    @PostMapping("/draft")
    @PreAuthorize("hasRole('PARTNER')")
    public String saveDraft(
            @RequestParam(value = "orderId", required = false) Long orderId,
            @RequestParam("exportCode") String exportCode,
            @RequestParam("partnerId") Long partnerId,
            @RequestParam("warehouseId") Long warehouseId,
            @RequestParam("exportDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate exportDate,
            @RequestParam(value = "destinationCountry", required = false) String destinationCountry,
            @RequestParam(value = "transportMode", required = false) String transportMode,
            @RequestParam(value = "incoterm", required = false) String incoterm,
            @RequestParam("productIds") List<Long> productIds,
            @RequestParam("quantities") List<Integer> quantities,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        String targetRole = hasManagerOrAdmin(authentication) ? "WAREHOUSE_MANAGER" : "WAREHOUSE_STAFF";
        String redirectTo = "/export";
        try {
            ExportOrder order;
            if (orderId != null) {
                order = exportFormService.updateExportOrder(
                        orderId,
                        partnerId,
                        warehouseId,
                        exportDate,
                        destinationCountry,
                        transportMode,
                        incoterm,
                        productIds,
                        quantities,
                        ExportStatus.DRAFT
                );
            } else {
                order = exportFormService.createExportOrder(
                        exportCode,
                        partnerId,
                        warehouseId,
                        exportDate,
                        destinationCountry,
                        transportMode,
                        incoterm,
                        productIds,
                        quantities,
                        ExportStatus.DRAFT,
                        authentication.getName()
                );
            }
            int totalQuantity = exportFormService.calculateNormalizedTotal(productIds, quantities);
            String warning = transactionAnomalyService.buildExportWarning(totalQuantity);
            String newValue = String.format(
                    "exportCode=%s; status=%s; partnerId=%s; warehouseId=%s; itemCount=%d; totalQuantity=%d%s",
                    order.getExportCode(),
                    order.getStatus(),
                    partnerId,
                    warehouseId,
                    productIds.size(),
                    totalQuantity,
                    warning == null ? "" : "; warning=" + warning
            );
            String action = orderId == null ? "CREATE" : "UPDATE_DRAFT";
            auditLogService.createForCurrentUserOrThrow(
                    action,
                    "EXPORT_ORDER",
                    order.getId(),
                    null,
                    newValue,
                    request.getRemoteAddr()
            );
            String message = orderId == null
                    ? "Đã lưu bản nháp: " + order.getExportCode()
                    : "Đã cập nhật bản nháp: " + order.getExportCode();
            redirectAttributes.addFlashAttribute("successMessage", message);
            if (hasRole(authentication, "PARTNER")) {
                redirectTo = "/export";
            }
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            notificationService.createJobFailureAlert(
                    "EXPORT_DRAFT",
                    "Lưu bản nháp đơn xuất thất bại (" + exportCode + "): " + ex.getMessage(),
                    targetRole,
                    "EXPORT_ORDER",
                    orderId
            );
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi lưu bản nháp: " + ex.getMessage());
            notificationService.createJobFailureAlert(
                    "EXPORT_DRAFT",
                    "Lưu bản nháp đơn xuất thất bại (" + exportCode + "): " + ex.getMessage(),
                    targetRole,
                    "EXPORT_ORDER",
                    orderId
            );
        }
        return "redirect:" + redirectTo;
    }

    /**
     * Gui don DRAFT vao quy trinh duyet.
     *
     * @return redirect ve trang quan ly hoac chi tiet don
     */
    @PostMapping("/submit")
    @PreAuthorize("hasRole('PARTNER')")
    public String submitForApproval(
            @RequestParam(value = "orderId", required = false) Long orderId,
            @RequestParam("exportCode") String exportCode,
            @RequestParam("partnerId") Long partnerId,
            @RequestParam("warehouseId") Long warehouseId,
            @RequestParam("exportDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate exportDate,
            @RequestParam(value = "destinationCountry", required = false) String destinationCountry,
            @RequestParam(value = "transportMode", required = false) String transportMode,
            @RequestParam(value = "incoterm", required = false) String incoterm,
            @RequestParam("productIds") List<Long> productIds,
            @RequestParam("quantities") List<Integer> quantities,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        boolean managerOrAdmin = hasManagerOrAdmin(authentication);
        String targetRole = managerOrAdmin ? "WAREHOUSE_MANAGER" : "WAREHOUSE_STAFF";
        String redirectTo = "/export";
        try {
            ExportStatus initialStatus = ExportStatus.DRAFT;
            ExportOrder order;
            if (orderId != null) {
                order = exportFormService.updateExportOrder(
                        orderId,
                        partnerId,
                        warehouseId,
                        exportDate,
                        destinationCountry,
                        transportMode,
                        incoterm,
                        productIds,
                        quantities,
                        initialStatus
                );
            } else {
                order = exportFormService.createExportOrder(
                        exportCode,
                        partnerId,
                        warehouseId,
                        exportDate,
                        destinationCountry,
                        transportMode,
                        incoterm,
                        productIds,
                        quantities,
                        initialStatus,
                        authentication.getName()
                );
            }
            order = exportOrderService.submitForApproval(order.getId(), false);
            int totalQuantity = exportFormService.calculateNormalizedTotal(productIds, quantities);
            String warning = transactionAnomalyService.buildExportWarning(totalQuantity);
            String newValue = String.format(
                    "exportCode=%s; status=%s; partnerId=%s; warehouseId=%s; itemCount=%d; totalQuantity=%d%s",
                    order.getExportCode(),
                    order.getStatus(),
                    partnerId,
                    warehouseId,
                    productIds.size(),
                    totalQuantity,
                    warning == null ? "" : "; warning=" + warning
            );
            String action = orderId == null ? "SUBMIT_APPROVAL" : "UPDATE_SUBMIT";
            auditLogService.createForCurrentUserOrThrow(
                    action,
                    "EXPORT_ORDER",
                    order.getId(),
                    null,
                    newValue,
                    request.getRemoteAddr()
            );
            String msg = order.getStatus() == ExportStatus.PENDING_IMPORT
                    ? "Don xuat da chuyen sang cho nhap hang: " + order.getExportCode()
                    : "Don xuat da chuyen sang cho duyet: " + order.getExportCode();
            redirectAttributes.addFlashAttribute("successMessage", msg);
            if (hasRole(authentication, "PARTNER")) {
                redirectTo = "/exports/" + order.getId();
            }
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            notificationService.createJobFailureAlert(
                    "EXPORT_SUBMIT",
                    "Gửi duyệt đơn xuất thất bại (" + exportCode + "): " + ex.getMessage(),
                    targetRole,
                    "EXPORT_ORDER",
                    orderId
            );
        } catch (Exception ex) {
            redirectAttributes.addFlashAttribute("errorMessage", "Lỗi khi gửi duyệt: " + ex.getMessage());
            notificationService.createJobFailureAlert(
                    "EXPORT_SUBMIT",
                    "Gửi duyệt đơn xuất thất bại (" + exportCode + "): " + ex.getMessage(),
                    targetRole,
                    "EXPORT_ORDER",
                    orderId
            );
        }
        return "redirect:" + redirectTo;
    }

    private void populateFormData(Model model) {
        model.addAttribute("exportCode", exportFormService.generateExportCode());
        model.addAttribute("warehouses", exportFormService.getWarehouses());
        model.addAttribute("partners", exportFormService.getPartners());
        model.addAttribute("products", exportFormService.getProducts());
        model.addAttribute("defaultStatus", "Bản nháp (DRAFT)");
        model.addAttribute("destinationCountries", List.of("VN", "US", "JP", "KR", "DE", "GB", "AU"));
        model.addAttribute("transportModes", List.of("ROAD", "SEA", "AIR", "RAIL"));
        model.addAttribute("cargoTypes", List.of("Gạo", "Thực phẩm", "Nông sản thô", "Đã chế biến"));
    }

    private boolean hasManagerOrAdmin(Authentication authentication) {
        if (authentication == null) {
            return false;
        }
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            String role = authority.getAuthority();
            if ("ROLE_WAREHOUSE_MANAGER".equals(role) || "WAREHOUSE_MANAGER".equals(role)) {
                return true;
            }
        }
        return false;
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

    private Map<String, String> buildStatusLabels() {
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put(ExportStatus.DRAFT.name(), "Bản nháp");
        labels.put(ExportStatus.PENDING_APPROVAL.name(), "Chờ duyệt");
        labels.put(ExportStatus.PENDING_IMPORT.name(), "Cho nhap hang");
        labels.put(ExportStatus.APPROVED.name(), "Chờ xuất kho");
        labels.put(ExportStatus.READY_TO_SHIP.name(), "Chờ xuất kho");
        labels.put(ExportStatus.IN_TRANSIT.name(), "Chờ xuất kho");
        labels.put(ExportStatus.COMPLETED.name(), "Hoàn tất");
        labels.put(ExportStatus.CANCELLED.name(), "Đã hủy");
        return labels;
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
