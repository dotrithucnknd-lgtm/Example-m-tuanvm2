package com.cereal_management.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.cereal_management.model.Product;
import com.cereal_management.model.User;
import com.cereal_management.repository.ProductRepository;
import com.cereal_management.repository.UserRepository;

@Controller
public class ProductController {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    private static final String UPLOAD_DIR = "public/images/products/";

    /**
     * Hiển thị danh sách sản phẩm công khai (chỉ APPROVED)
     */
    @GetMapping({"/products/public", "/publicProduct"})
    public String listApprovedProducts(Model model) {
        List<Product> approvedProducts = productRepository.findByApprovalStatus("APPROVED");
        model.addAttribute("listProducts", approvedProducts != null ? approvedProducts : new ArrayList<>());
        model.addAttribute("title", "Danh Sách Sản Phẩm");
        return "publicProduct";
    }

    /**
     * Hiển thị form thêm sản phẩm (Staff & Manager)
     */
    @GetMapping("/add-form")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public String showAddProductForm(Model model) {
        model.addAttribute("title", "Thêm Sản Phẩm Mới");
        return "product-form";
    }

    /**
     * Xử lý thêm sản phẩm
     * - Manager: Auto duyệt (APPROVED)
     * - Staff: Chờ duyệt (PENDING), bắt buộc ảnh
     */
    @PostMapping("/add")
    @PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public String addProduct(
            @RequestParam String productCode,
            @RequestParam String productName,
            @RequestParam String category,
            @RequestParam String unit,
            @RequestParam String origin,
            @RequestParam(required = false) MultipartFile productImage,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            // Lấy user hiện tại
            User currentUser = userRepository.findByEmailIgnoreCase(authentication.getName())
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

            // Tạo sản phẩm mới
            Product product = new Product();
            product.setProductCode(productCode);
            product.setProductName(productName);
            product.setCategory(category);
            product.setUnit(unit);
            product.setOrigin(origin);
            product.setStatus("ACTIVE");
            product.setCreatedBy(currentUser.getUserId());
            product.setCreatedDate(LocalDateTime.now());

            // Xác định approval status dựa trên vai trò
            product.setApprovalStatus(isManager ? "APPROVED" : "PENDING");

            // Lưu ảnh nếu có
            if (productImage != null && !productImage.isEmpty()) {
                String imagePath = saveProductImage(productImage, productCode);
                product.setImagePath(imagePath);
            }

            // Lưu sản phẩm
            productRepository.save(product);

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
    @GetMapping("/approval")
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
    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String approveProduct(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        try {
            Product product = productRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Product not found"));
            product.setApprovalStatus("APPROVED");
            productRepository.save(product);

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
    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String rejectProduct(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        try {
            Product product = productRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Product not found"));
            product.setApprovalStatus("REJECTED");
            productRepository.save(product);

            redirectAttributes.addFlashAttribute("success",
                    "Sản phẩm '" + product.getProductName() + "' bị từ chối!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error",
                    "Lỗi khi từ chối sản phẩm: " + e.getMessage());
        }
        return "redirect:/products/approval";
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