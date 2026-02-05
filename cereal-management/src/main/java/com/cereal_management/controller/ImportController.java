package com.cereal_management.controller;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.cereal_management.model.Product;
import com.cereal_management.model.Warehouse;
import com.cereal_management.repository.ProductRepository;
import com.cereal_management.repository.WarehouseRepository;

@Controller
@RequestMapping("/import")
public class ImportController {

    @Autowired
    private WarehouseRepository warehouseRepository;

    @Autowired
    private ProductRepository productRepository;

    @GetMapping
    public String showImportForm(Model model) {
        // Lấy tất cả warehouse
        List<Warehouse> warehouses = warehouseRepository.findAll();
        model.addAttribute("warehouses", warehouses != null ? warehouses : new ArrayList<Warehouse>());

        // Lấy tất cả product
        List<Product> products = productRepository.findAll();
        model.addAttribute("products", products != null ? products : new ArrayList<Product>());

        return "import-form";
    }
}
