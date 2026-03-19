package com.cereal_management.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import jakarta.servlet.http.HttpServletRequest;

import com.cereal_management.model.Product;
import com.cereal_management.model.User;
import com.cereal_management.repository.ProductRepository;
import com.cereal_management.repository.UserRepository;
import com.cereal_management.service.AuditLogService;
import com.cereal_management.service.CountryService;

@Controller
public class ProductController {

    private static final int PUBLIC_PRODUCT_PAGE_SIZE = 12;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CountryService countryService;

    @Autowired
    private AuditLogService auditLogService;

    private static final String UPLOAD_DIR = "public/images/products/";
    private static final Map<String, String> CATEGORY_OPTIONS = buildCategoryOptions();

    private static Map<String, String> buildCategoryOptions() {
        Map<String, String> options = new LinkedHashMap<>();
        options.put("Grain", "Ngũ Cốc");
        options.put("Rice", "Gạo");
        options.put("Wheat", "Lúa mì");
        options.put("Corn", "Bắp");
        options.put("Barley", "Đại mạch");
        options.put("Oats", "Yến mạch");
        options.put("Rye", "Lúa mạch đen");
        options.put("Sorghum", "Cao lương");
        options.put("Millet", "Kê");
        options.put("Flour", "Bột mì");
        options.put("Other", "Khác");
        return Collections.unmodifiableMap(options);
    }

    /**
     * Hiển thị danh sách sản phẩm công khai (chỉ APPROVED)
     */
    @GetMapping({"/products/public", "/publicProduct"})
    public String listApprovedProducts(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            Authentication authentication,
            Model model) {
        int safePage = Math.max(page, 0);
        Page<Product> approvedProducts = productRepository.searchApprovedProducts(
                search,
                category,
                status,
                PageRequest.of(safePage, PUBLIC_PRODUCT_PAGE_SIZE)
        );
        boolean isManager = hasRole(authentication, "ROLE_WAREHOUSE_MANAGER");
        boolean isStaff = hasRole(authentication, "ROLE_WAREHOUSE_STAFF");
        boolean isAdmin = hasRole(authentication, "ROLE_ADMIN");
        model.addAttribute("listProducts", approvedProducts != null ? approvedProducts.getContent() : new ArrayList<>());
        model.addAttribute("title", "Danh Sách Sản Phẩm");
        model.addAttribute("isManager", !isAdmin && isManager);
        model.addAttribute("canAddProduct", !isAdmin && (isManager || isStaff));
        model.addAttribute("categories", productRepository.findDistinctCategories());
        model.addAttribute("statuses", productRepository.findDistinctStatuses());
        model.addAttribute("search", search);
        model.addAttribute("category", category);
        model.addAttribute("status", status);
        model.addAttribute("currentPage", safePage);
        model.addAttribute("totalPages", approvedProducts == null ? 1 : Math.max(approvedProducts.getTotalPages(), 1));
        model.addAttribute("totalItems", approvedProducts == null ? 0 : approvedProducts.getTotalElements());
        return "publicProduct";
    }

    @GetMapping({"/products/check", "/products/validate"})
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    @ResponseBody
    public Map<String, Boolean> checkProductExists(
            @RequestParam(required = false) String productCode,
            @RequestParam(required = false) String productName) {
        String normalizedProductCode = normalizeProductCode(productCode);
        String normalizedProductName = trimToNull(productName);

        boolean codeExists = normalizedProductCode != null
                && productRepository.existsByProductCodeIgnoreCase(normalizedProductCode);
        boolean nameExists = normalizedProductName != null
                && productRepository.existsByProductNameIgnoreCase(normalizedProductName);

        Map<String, Boolean> response = new LinkedHashMap<>();
        response.put("codeExists", codeExists);
        response.put("nameExists", nameExists);
        return response;
    }

    /**
     * Hiển thị form thêm sản phẩm (Staff & Manager)
     */
    @GetMapping({"/add-form", "/products/add-form"})
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public String showAddProductForm(Model model) {
        model.addAttribute("title", "Thêm Sản Phẩm Mới");
        model.addAttribute("categoryOptions", CATEGORY_OPTIONS);
        model.addAttribute("countryOptions", countryService.getDisplayCountries());
        return "product-form";
    }

    /**
     * Xử lý thêm sản phẩm
     * - Manager: Auto duyệt (APPROVED)
     * - Staff: Chờ duyệt (PENDING), bắt buộc ảnh
     */
    @PostMapping({"/add", "/products/add"})
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public String addProduct(
            @RequestParam String productCode,
            @RequestParam String productName,
            @RequestParam String category,
            @RequestParam String unit,
            @RequestParam String origin,
            @RequestParam(required = false) MultipartFile productImage,
            HttpServletRequest request,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            String normalizedProductCode = normalizeProductCode(productCode);
            String normalizedProductName = trimToNull(productName);
            String normalizedCategory = trimToNull(category);
            String normalizedUnit = trimToNull(unit);
            String normalizedOrigin = trimToNull(origin);

            if (normalizedProductCode == null
                    || normalizedProductName == null
                    || normalizedCategory == null
                    || normalizedUnit == null
                    || normalizedOrigin == null) {
                redirectAttributes.addFlashAttribute("error", "Vui lòng nhập đầy đủ thông tin sản phẩm.");
                return "redirect:/products/add-form";
            }

            // Lấy user hiện tại
            String principalName = authentication.getName() == null ? "" : authentication.getName().trim();
            User currentUser = userRepository.findByEmailIgnoreCase(principalName)
                    .or(() -> userRepository.findByUsernameIgnoreCase(principalName))
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Kiểm tra vai trò
            boolean isStaff = authentication.getAuthorities().stream()
                    .anyMatch(auth -> auth.getAuthority().equals("ROLE_WAREHOUSE_STAFF"));
            boolean isManager = authentication.getAuthorities().stream()
                    .anyMatch(auth -> auth.getAuthority().equals("ROLE_WAREHOUSE_MANAGER"));

            // Kiểm tra Staff phải upload ảnh
            if (isStaff && (productImage == null || productImage.isEmpty())) {
                redirectAttributes.addFlashAttribute("error",
                        "Nhân viên phải upload ảnh sản phẩm!");
                return "redirect:/products/add-form";
            }

            if (!CATEGORY_OPTIONS.containsKey(normalizedCategory)) {
                redirectAttributes.addFlashAttribute("error", "Phân loại sản phẩm không hợp lệ.");
                return "redirect:/products/add-form";
            }

            if (productRepository.existsByProductCodeIgnoreCase(normalizedProductCode)) {
                redirectAttributes.addFlashAttribute("error", "Mã sản phẩm đã tồn tại.");
                return "redirect:/products/add-form";
            }

            if (!countryService.isValidCountry(normalizedOrigin)) {
                redirectAttributes.addFlashAttribute("error", "Xuất xứ không hợp lệ. Vui lòng chọn quốc gia hợp lệ.");
                return "redirect:/products/add-form";
            }

            // Tạo sản phẩm mới
            Product product = new Product();
            product.setProductCode(normalizedProductCode);
            product.setProductName(normalizedProductName);
            product.setCategory(normalizedCategory);
            product.setUnit(normalizedUnit);
            product.setOrigin(normalizedOrigin);
            product.setStatus("ACTIVE");
            product.setCreatedBy(currentUser.getUserId());
            product.setCreatedDate(LocalDateTime.now());

            // Xác định approval status dựa trên vai trò
            product.setApprovalStatus(isManager ? "APPROVED" : "PENDING");

            // Lưu ảnh nếu có
            if (productImage != null && !productImage.isEmpty()) {
                String imagePath = saveProductImage(productImage, normalizedProductCode);
                product.setImagePath(imagePath);
            }

            // Lưu sản phẩm
            productRepository.save(product);

            try {
                String newValue = "code=" + product.getProductCode()
                        + "; name=" + product.getProductName()
                        + "; category=" + product.getCategory()
                        + "; unit=" + product.getUnit()
                        + "; origin=" + product.getOrigin()
                        + "; approvalStatus=" + product.getApprovalStatus();
                auditLogService.createForCurrentUser(
                        "CREATE_PRODUCT",
                        "PRODUCT",
                        product.getProductId(),
                        null,
                        newValue,
                        request == null ? null : request.getRemoteAddr()
                );
            } catch (Exception ex) {
                // Không chặn luồng nghiệp vụ nếu ghi audit lỗi.
            }

            // Thông báo thành công
            if (isManager) {
                redirectAttributes.addFlashAttribute("success",
                        "Sản phẩm được thêm thành công và auto duyệt!");
            } else {
                redirectAttributes.addFlashAttribute("success",
                        "Sản phẩm được thêm thành công! Chờ Manager duyệt.");
            }

            return "redirect:/products/public";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error",
                    "Lỗi khi thêm sản phẩm: " + e.getMessage());
            return "redirect:/products/add-form";
        }
    }

    /**
     * Hiển thị trang duyệt sản phẩm (chỉ Manager)
     */
    @GetMapping({"/approval", "/products/approval"})
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String showApprovalPage(Model model) {
        // Sản phẩm chờ duyệt
        List<Product> pendingProducts = productRepository.findByApprovalStatus("PENDING");
        // Sản phẩm đã duyệt
        List<Product> approvedProducts = productRepository.findByApprovalStatus("APPROVED");
        // Sản phẩm bị từ chối
        List<Product> rejectedProducts = productRepository.findByApprovalStatus("REJECTED");

        model.addAttribute("pendingProducts", pendingProducts);
        model.addAttribute("approvedProducts", approvedProducts);
        model.addAttribute("rejectedProducts", rejectedProducts);

        model.addAttribute("pendingCount", pendingProducts.size());
        model.addAttribute("approvedCount", approvedProducts.size());
        model.addAttribute("rejectedCount", rejectedProducts.size());

        model.addAttribute("title", "Duyệt Sản Phẩm");
        return "product-approval";
    }

    /**
     * Duyệt sản phẩm (Manager)
     */
    @PostMapping({"/{id}/approve", "/products/{id}/approve"})
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String approveProduct(
            @PathVariable Long id,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            Product product = productRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Product not found"));
            String oldStatus = product.getApprovalStatus();
            product.setApprovalStatus("APPROVED");
            productRepository.save(product);

            try {
                auditLogService.createForCurrentUser(
                        "APPROVE_PRODUCT",
                        "PRODUCT",
                        id,
                        "approval_status=" + oldStatus,
                        "approval_status=APPROVED",
                        request == null ? null : request.getRemoteAddr()
                );
            } catch (Exception ex) {
                // Không chặn luồng nghiệp vụ nếu ghi audit lỗi.
            }

            redirectAttributes.addFlashAttribute("success",
                    "Sản phẩm '" + product.getProductName() + "' được duyệt thành công!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error",
                    "Lỗi khi duyệt sản phẩm: " + e.getMessage());
        }
        return "redirect:/products/approval";
    }

    /**
     * Từ chối sản phẩm (Manager)
     */
    @PostMapping({"/{id}/reject", "/products/{id}/reject"})
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String rejectProduct(
            @PathVariable Long id,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        try {
            Product product = productRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Product not found"));
            String oldStatus = product.getApprovalStatus();
            product.setApprovalStatus("REJECTED");
            productRepository.save(product);

            try {
                auditLogService.createForCurrentUser(
                        "REJECT_PRODUCT",
                        "PRODUCT",
                        id,
                        "approval_status=" + oldStatus,
                        "approval_status=REJECTED",
                        request == null ? null : request.getRemoteAddr()
                );
            } catch (Exception ex) {
                // Không chặn luồng nghiệp vụ nếu ghi audit lỗi.
            }

            redirectAttributes.addFlashAttribute("success",
                    "Sản phẩm '" + product.getProductName() + "' bị từ chối!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error",
                    "Lỗi khi từ chối sản phẩm: " + e.getMessage());
        }
        return "redirect:/products/approval";
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String normalizeProductCode(String value) {
        String trimmed = trimToNull(value);
        return trimmed == null ? null : trimmed.toUpperCase();
    }

    private static boolean hasRole(Authentication authentication, String role) {
        if (authentication == null || authentication.getAuthorities() == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .anyMatch(a -> role.equals(a.getAuthority()));
    }

    /**
     * Lưu ảnh sản phẩm
     */
    private String saveProductImage(MultipartFile file, String productCode) throws IOException {
        // Tạo thư mục nếu chưa tồn tại
        Path uploadPath = Paths.get(UPLOAD_DIR);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        // Tạo tên file unique
        String extension = file.getOriginalFilename()
                .substring(file.getOriginalFilename().lastIndexOf("."));
        String fileName = productCode + "_" + UUID.randomUUID() + extension;

        // Lưu file
        Path filePath = uploadPath.resolve(fileName);
        Files.write(filePath, file.getBytes());

        // Trả về đường dẫn lưu trong DB
        return "/images/products/" + fileName;
    }
}
