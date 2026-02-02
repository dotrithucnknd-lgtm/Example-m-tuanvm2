package com.cereal_management.controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.cereal_management.model.Product;
import com.cereal_management.repository.ProductRepository;

/**
 * InventoryController - Xử lý trang quản lý hàng tồn kho
 */
@Controller
@RequestMapping("/inventory")
public class InventoryController {

    @Autowired
    private ProductRepository productRepository;

    /**
     * Hiển thị trang quản lý hàng tồn kho
     */
    @GetMapping
    public String inventory(Model model) {
        // Lấy danh sách sản phẩm từ database
        List<Product> products = productRepository.findAll();
        
        // Đảm bảo không null
        if (products == null) {
            products = new ArrayList<>();
        }
        
        model.addAttribute("title", "Inventory Management Tool");
        model.addAttribute("products", products);
        
        return "inventory";
    }
}
