package com.cereal_management.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cereal_management.dto.StorageLocationRequest;
import com.cereal_management.dto.StorageLocationTreeNode;
import com.cereal_management.dto.StorageLocationView;
import com.cereal_management.dto.LocationInventoryView;
import com.cereal_management.service.StorageLocationService;

@RestController
@RequestMapping("/api/locations")
@PreAuthorize("hasAnyRole('WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
public class StorageLocationApiController {

    private final StorageLocationService storageLocationService;

    public StorageLocationApiController(StorageLocationService storageLocationService) {
        this.storageLocationService = storageLocationService;
    }

    @PostMapping
    public StorageLocationView create(@RequestBody StorageLocationRequest request) {
        return storageLocationService.create(request);
    }

    @PutMapping("/{id}")
    public StorageLocationView update(
            @PathVariable("id") Long id,
            @RequestBody StorageLocationRequest request
    ) {
        return storageLocationService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        storageLocationService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/tree")
    public List<StorageLocationTreeNode> getTree(@RequestParam("warehouseId") Long warehouseId) {
        return storageLocationService.getLocationTree(warehouseId);
    }

    @GetMapping
    public List<StorageLocationView> getLocations(@RequestParam("warehouseId") Long warehouseId) {
        return storageLocationService.getLocations(warehouseId);
    }

    @GetMapping("/next-code")
    public Map<String, String> getNextCode(@RequestParam("warehouseId") Long warehouseId) {
        Map<String, String> response = new HashMap<>();
        response.put("code", storageLocationService.getNextCode(warehouseId));
        return response;
    }

    @GetMapping("/{id}/inventory")
    public List<LocationInventoryView> getInventory(@PathVariable("id") Long id) {
        return storageLocationService.getInventoryByLocation(id);
    }
}
