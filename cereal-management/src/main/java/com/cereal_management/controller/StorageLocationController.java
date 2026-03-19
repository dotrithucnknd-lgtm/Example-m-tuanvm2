package com.cereal_management.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.cereal_management.repository.WarehouseRepository;

@Controller
@RequestMapping("/storage-locations")
@PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
public class StorageLocationController {

    private final WarehouseRepository warehouseRepository;

    public StorageLocationController(WarehouseRepository warehouseRepository) {
        this.warehouseRepository = warehouseRepository;
    }

    @GetMapping
    public String storageLocations(Model model) {
        model.addAttribute("warehouses", warehouseRepository.findAll());
        return "storage-locations";
    }
}
