package com.cereal_management.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.cereal_management.repository.WarehouseRepository;

@Controller
@RequestMapping("/")
public class DashboardController {
    @Autowired
    private WarehouseRepository warehouseRepository;

    @GetMapping("dashboard")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','PARTNER')")
    public String dashboard(Model model) {
        model.addAttribute("title", "Bang Dieu Khien");
        model.addAttribute("warehouses", warehouseRepository.findAll());
        return "dashboard";
    }
}


