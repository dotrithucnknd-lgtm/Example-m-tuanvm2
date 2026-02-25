package com.cereal_management.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.cereal_management.model.Warehouse;
import com.cereal_management.repository.ClimateZoneRepository;
import com.cereal_management.repository.WarehouseRepository;

@Controller
@RequestMapping("/warehouses")
@PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
public class WarehouseController {

    @Autowired
    private WarehouseRepository warehouseRepository;

    @Autowired
    private ClimateZoneRepository climateZoneRepository;

    @GetMapping
    public String listWarehouses(Model model) {
        model.addAttribute("warehouses", warehouseRepository.findAll());
        return "warehouse-list";
    }

    @GetMapping("/new")
    public String showAddForm(Model model) {
        model.addAttribute("warehouse", new Warehouse());
        model.addAttribute("allZones", climateZoneRepository.findAll());
        return "warehouse-form";
    }

    @PostMapping("/save")
    public String saveWarehouse(@ModelAttribute("warehouse") Warehouse warehouse, Model model) {
        // Validation: Kiểm tra ID có tồn tại trong bảng CLIMATE_ZONE không
        if (warehouse.getClimateZoneId() == null
                || !climateZoneRepository.existsById(warehouse.getClimateZoneId())) {

            model.addAttribute("error", "Vùng khí hậu không hợp lệ hoặc không tồn tại!");
            model.addAttribute("allZones", climateZoneRepository.findAll());
            return "warehouse-form";
        }

        warehouseRepository.save(warehouse);
        return "redirect:/warehouses";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Long id, Model model) {
        Warehouse warehouse = warehouseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Invalid warehouse Id:" + id));
        model.addAttribute("warehouse", warehouse);
        model.addAttribute("allZones", climateZoneRepository.findAll());
        return "warehouse-form";
    }

    @GetMapping("/delete/{id}")
    public String deleteWarehouse(@PathVariable("id") Long id) {
        warehouseRepository.deleteById(id);
        return "redirect:/warehouses";
    }
}
