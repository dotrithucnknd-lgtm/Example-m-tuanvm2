package com.cereal_management.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.cereal_management.model.Product;
import com.cereal_management.repository.ProductRepository;

/**
 * InventoryController - Xử lý trang quản lý hàng tồn kho
 */
@Controller
@RequestMapping("/inventory")
@PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF','PARTNER')")
public class InventoryController {

    @Autowired
    private ProductRepository productRepository;

    /**
     * Hiển thị trang quản lý hàng tồn kho với tìm kiếm / lọc / sắp xếp phía backend
     */
    @GetMapping
    public String inventory(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "productCode") String sortField,
            @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Model model) {

        // Cấu hình sort
        Sort sort = Sort.by(sortField);
        if ("desc".equalsIgnoreCase(sortDir)) {
            sort = sort.descending();
        } else {
            sort = sort.ascending();
        }

        Pageable pageable = PageRequest.of(page, size, sort);

        // Chọn query phù hợp dựa trên tham số
        Page<Product> productPage;
        boolean hasSearch = search != null && !search.trim().isEmpty();
        boolean hasCategory = category != null && !category.trim().isEmpty();
        boolean hasStatus = status != null && !status.trim().isEmpty();

        if (hasSearch) {
            // Ưu tiên search theo SKU / tên
            productPage = productRepository
                    .findByProductCodeContainingIgnoreCaseOrProductNameContainingIgnoreCase(
                            search.trim(), search.trim(), pageable);
        } else if (hasCategory && hasStatus) {
            productPage = productRepository.findByCategoryAndStatus(category.trim(), status.trim(), pageable);
        } else if (hasCategory) {
            productPage = productRepository.findByCategory(category.trim(), pageable);
        } else if (hasStatus) {
            productPage = productRepository.findByStatus(status.trim(), pageable);
        } else {
            productPage = productRepository.findAll(pageable);
        }

        // Danh sách cho dropdown filter
        model.addAttribute("categories", productRepository.findDistinctCategories());
        model.addAttribute("statuses", productRepository.findDistinctStatuses());

        // Dữ liệu bảng + phân trang
        model.addAttribute("title", "Inventory Management Tool");
        model.addAttribute("products", productPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", productPage.getTotalPages());
        model.addAttribute("pageSize", size);

        // Giữ lại tham số filter / sort để hiển thị lại trên UI
        model.addAttribute("search", search);
        model.addAttribute("category", category);
        model.addAttribute("status", status);
        model.addAttribute("sortField", sortField);
        model.addAttribute("sortDir", sortDir);

        return "inventory";
    }
}
