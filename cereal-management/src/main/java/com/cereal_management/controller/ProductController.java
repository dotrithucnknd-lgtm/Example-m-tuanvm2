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

@Controller
@RequestMapping("publicProduct")
public class ProductController {

    @Autowired
    private ProductRepository productRepository;

    @GetMapping
    public String listAllProduct(Model model) {
        // Lấy tất cả product từ database
        List<Product> listProducts = productRepository.findAll();
        
        model.addAttribute("listProducts", listProducts != null ? listProducts : new ArrayList<Product>());
        return "publicProduct"; // Tên file HTML của bạn
    }
}