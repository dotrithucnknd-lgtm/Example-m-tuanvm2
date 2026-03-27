package com.cereal_management.controller;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cereal_management.dto.ExportDetailTimelineItem;
import com.cereal_management.dto.ExportOrderItemView;
import com.cereal_management.model.ExportOrder;
import com.cereal_management.model.ExportStatus;
import com.cereal_management.model.Partner;
import com.cereal_management.model.User;
import com.cereal_management.repository.PartnerRepository;
import com.cereal_management.repository.UserRepository;
import com.cereal_management.service.ExportOrderService;

@Controller
@RequestMapping("/exports")
public class ExportDetailController {

    private final ExportOrderService exportOrderService;
    private final UserRepository userRepository;
    private final PartnerRepository partnerRepository;

    public ExportDetailController(
            ExportOrderService exportOrderService,
            UserRepository userRepository,
            PartnerRepository partnerRepository
    ) {
        this.exportOrderService = exportOrderService;
        this.userRepository = userRepository;
        this.partnerRepository = partnerRepository;
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF','PARTNER')")
    public String viewDetail(
            @PathVariable Long id,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        ExportOrder exportOrder = exportOrderService.findById(id);
        if (exportOrder == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy đơn xuất.");
            return "redirect:/export/create";
        }
        if (!canPartnerAccess(authentication, exportOrder)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bạn không có quyền xem đơn xuất này.");
            return "redirect:/export/create";
        }

        List<ExportOrderItemView> detailItems = exportOrderService.findItemsByOrderId(id);
        String statusLabel = statusLabel(exportOrder.getStatus());
        String ownerLabel = resolveOwnerLabel(exportOrder.getAssignedTo());

        boolean isPartner = hasRole(authentication, "PARTNER");
        boolean isManager = hasRole(authentication, "WAREHOUSE_MANAGER");
        boolean isStaff = hasRole(authentication, "WAREHOUSE_STAFF");
        boolean isOps = isManager || isStaff;

        boolean showSubmit = isOps && exportOrder.getStatus() == ExportStatus.DRAFT;
        boolean showApprove = isOps && exportOrder.getStatus() == ExportStatus.PENDING_APPROVAL;
        boolean showComplete = isManager && (exportOrder.getStatus() == ExportStatus.APPROVED
                || exportOrder.getStatus() == ExportStatus.READY_TO_SHIP
                || exportOrder.getStatus() == ExportStatus.IN_TRANSIT);
        boolean showCancel = (isPartner || isOps)
                && exportOrder.getStatus() != ExportStatus.COMPLETED
                && exportOrder.getStatus() != ExportStatus.CANCELLED;

        model.addAttribute("exportOrder", exportOrder);
        model.addAttribute("detailItems", detailItems);
        model.addAttribute("timelineItems", buildTimeline(exportOrder));
        model.addAttribute("statusLabel", statusLabel);
        model.addAttribute("kpiRiskScore", 0);
        model.addAttribute("kpiOwner", ownerLabel);
        model.addAttribute("showSubmit", showSubmit);
        model.addAttribute("showApprove", showApprove);
        model.addAttribute("showComplete", showComplete);
        model.addAttribute("showCancel", showCancel);
        model.addAttribute("showActions", showSubmit || showApprove || showComplete || showCancel);
        return "export-detail";
    }

    private List<ExportDetailTimelineItem> buildTimeline(ExportOrder exportOrder) {
        List<ExportDetailTimelineItem> timeline = new java.util.ArrayList<>();
        if (exportOrder.getCreatedDate() != null) {
            timeline.add(new ExportDetailTimelineItem(
                    exportOrder.getCreatedDate(),
                    "Khởi tạo đơn xuất",
                    "Đơn " + safeDisplay(exportOrder.getExportCode()) + " được tạo bởi " + safeDisplay(exportOrder.getCreatedBy())
            ));
        }
        LocalDateTime statusTime = exportOrder.getCreatedDate();
        timeline.add(new ExportDetailTimelineItem(
                statusTime,
                "Trạng thái hiện tại: " + statusLabel(exportOrder.getStatus()),
                "Người phụ trách: " + resolveOwnerLabel(exportOrder.getAssignedTo())
        ));
        timeline.sort(Comparator.comparing(
                ExportDetailTimelineItem::getTimestamp,
                Comparator.nullsLast(Comparator.reverseOrder())
        ));
        return timeline;
    }

    private String statusLabel(ExportStatus status) {
        if (status == null) {
            return "Không rõ";
        }
        return switch (status) {
            case DRAFT -> "Bản nháp";
            case PENDING_APPROVAL -> "Chờ duyệt";
            case PENDING_IMPORT -> "Chờ nhập hàng";
            case APPROVED, READY_TO_SHIP, IN_TRANSIT -> "Chờ xuất kho";
            case COMPLETED -> "Hoàn tất";
            case CANCELLED -> "Đã hủy";
        };
    }

    private String resolveOwnerLabel(Long assignedTo) {
        if (assignedTo == null) {
            return "Chưa phân công";
        }
        return userRepository.findById(assignedTo)
                .map(user -> user.getFullName() == null || user.getFullName().isBlank()
                        ? user.getUsername()
                        : user.getFullName())
                .orElse("Chưa phân công");
    }

    private boolean hasRole(Authentication authentication, String role) {
        if (authentication == null || role == null || role.isBlank()) {
            return false;
        }
        String normalized = role.trim().toUpperCase(Locale.ROOT);
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            String value = authority.getAuthority();
            if (value == null) {
                continue;
            }
            String raw = value.trim().toUpperCase(Locale.ROOT);
            if (raw.equals(normalized) || raw.equals("ROLE_" + normalized)) {
                return true;
            }
        }
        return false;
    }

    private boolean canPartnerAccess(Authentication authentication, ExportOrder order) {
        if (!hasRole(authentication, "PARTNER")) {
            return true;
        }
        if (authentication == null || order == null || order.getPartnerName() == null) {
            return false;
        }
        User user = userRepository.findByUsername(authentication.getName()).orElse(null);
        if (user == null || user.getPartnerId() == null) {
            return false;
        }
        Partner partner = partnerRepository.findById(user.getPartnerId()).orElse(null);
        if (partner == null || partner.getPartnerName() == null) {
            return false;
        }
        return partner.getPartnerName().equalsIgnoreCase(order.getPartnerName());
    }

    private String safeDisplay(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
