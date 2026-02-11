package com.cereal_management.controller;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.cereal_management.model.Product;
import com.cereal_management.model.Warehouse;
import com.cereal_management.repository.ProductRepository;
import com.cereal_management.repository.WarehouseRepository;

/**
 * ExportController
 * Hiển thị form tạo đơn xuất hàng và xử lý lưu đơn (demo backend).
 */
@Controller
@RequestMapping("/export")
public class ExportController {

    @Autowired
    private WarehouseRepository warehouseRepository;

    @Autowired
    private ProductRepository productRepository;

    /**
     * Hiển thị trang tạo đơn xuất hàng.
     */
    @GetMapping
    public String showExportForm(Model model) {
        // Lấy tất cả warehouse
        List<Warehouse> warehouses = warehouseRepository.findAll();
        model.addAttribute("warehouses", warehouses != null ? warehouses : new ArrayList<Warehouse>());

        // Lấy tất cả product
        List<Product> products = productRepository.findAll();
        model.addAttribute("products", products != null ? products : new ArrayList<Product>());

        // Trả về template export-form.html trong /templates
        return "export-form";
    }

    /**
     * Xử lý submit form tạo đơn xuất hàng (demo backend).
     * Nhận dữ liệu từ form và hiển thị lại form cùng thông báo thành công / lỗi.
     */
    @PostMapping("/save")
    public String saveExport(
            @RequestParam("warehouseId") Long warehouseId,
            @RequestParam("exportDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate exportDate,
            @RequestParam("customer") String customer,
            @RequestParam("orderNumber") String orderNumber,

            @RequestParam("productIds") List<Long> productIds,
            @RequestParam("batchCodes") List<String> batchCodes,
            @RequestParam("quantities") List<Integer> quantities,
            @RequestParam("units") List<String> units,
            @RequestParam(value = "notes", required = false) List<String> notes,

            @RequestParam("destination") String destination,
            @RequestParam(value = "contactPerson", required = false) String contactPerson,
            @RequestParam(value = "exportNote", required = false) String exportNote,

            Model model) {

        // Kiểm tra tối thiểu: phải có ít nhất 1 dòng sản phẩm
        if (productIds == null || productIds.isEmpty()) {
            model.addAttribute("errorMessage", "Đơn xuất hàng phải có ít nhất 1 sản phẩm.");
            return showExportForm(model);
        }

        int size = productIds.size();
        if (batchCodes == null || quantities == null || units == null
                || batchCodes.size() != size
                || quantities.size() != size
                || units.size() != size) {

            model.addAttribute("errorMessage", "Dữ liệu chi tiết sản phẩm không hợp lệ (số lượng cột không khớp).");
            return showExportForm(model);
        }

        // DEMO: In ra log server để kiểm tra dữ liệu, sau này có thể map sang Entity và lưu DB
        System.out.println("=== TẠO ĐƠN XUẤT HÀNG (DEMO BACKEND) ===");
        System.out.println("Kho xuất ID: " + warehouseId);
        System.out.println("Ngày xuất: " + exportDate);
        System.out.println("Khách hàng: " + customer);
        System.out.println("Số đơn hàng: " + orderNumber);
        System.out.println("Địa điểm giao: " + destination);
        System.out.println("Người liên hệ: " + contactPerson);
        System.out.println("Ghi chú chung: " + exportNote);

        for (int i = 0; i < size; i++) {
            String note = (notes != null && notes.size() > i) ? notes.get(i) : null;
            System.out.println(String.format(
                    "Sản phẩm %d: productId=%d, batchCode=%s, quantity=%d, unit=%s, note=%s",
                    (i + 1),
                    productIds.get(i),
                    batchCodes.get(i),
                    quantities.get(i),
                    units.get(i),
                    note));
        }

        // Thêm thông báo thành công để hiển thị trên form
        model.addAttribute("successMessage",
                "Tạo đơn xuất hàng (demo backend) thành công với " + size + " dòng sản phẩm.");

        // Hiển thị lại form với danh sách kho + sản phẩm đầy đủ
        return showExportForm(model);
    }
}

