package com.cereal_management.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.cereal_management.dto.OpenMeteoResponse;
import com.cereal_management.repository.ExportOrderRepository;
import com.cereal_management.repository.ImportDetailRepository;
import com.cereal_management.repository.WarehouseRepository;
import com.cereal_management.service.WeatherService;

@Controller
@RequestMapping("/")
public class DashboardController {

    @Autowired
    private WarehouseRepository warehouseRepository;

    @Autowired
    private ImportDetailRepository importDetailRepository;

    @Autowired
    private ExportOrderRepository exportOrderRepository;

    @Autowired
    private WeatherService weatherService;

    private static final int DAYS_LOOKBACK = 30;

    @GetMapping("dashboard")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','PARTNER')")
    public String dashboard(Model model, Authentication authentication) {
        model.addAttribute("title", "Bang Dieu Khien");
        model.addAttribute("warehouses", warehouseRepository.findAll());

        boolean canViewAnalytics = hasAnyRole(authentication, "ROLE_ADMIN", "ROLE_WAREHOUSE_MANAGER");
        model.addAttribute("canViewAnalytics", canViewAnalytics);

        addWeatherData(model);

        return "dashboard";
    }

    @GetMapping("api/dashboard/chart-data")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER')")
    @ResponseBody
    public ResponseEntity<?> getChartData(
            @RequestParam(defaultValue = "MONTH") String filterType,
            @RequestParam(required = false) String filterValue
    ) {
        try {
            Map<String, Object> response = new HashMap<>();
            LocalDate today = LocalDate.now();

            if ("DAY".equalsIgnoreCase(filterType)) {
                // Lấy dữ liệu hôm nay
                response.put("importData", getImportDataByDay(today));
                response.put("exportData", getExportDataByDay(today));
                response.put("trendData", getTrendDataByDay(today));
                response.put("labels", Collections.singletonList(today.toString()));
            } else if ("MONTH".equalsIgnoreCase(filterType)) {
                // Lấy dữ liệu tháng
                int daysInMonth = today.lengthOfMonth();
                response.put("importData", getImportDataByMonth(today));
                response.put("exportData", getExportDataByMonth(today));
                response.put("trendData", getTrendDataByMonth(today));

                List<String> labels = new ArrayList<>();
                for (int i = 1; i <= daysInMonth; i++) {
                    labels.add("Ngày " + i);
                }
                response.put("labels", labels);
            } else if ("YEAR".equalsIgnoreCase(filterType)) {
                // Lấy dữ liệu năm
                response.put("importData", getImportDataByYear(today));
                response.put("exportData", getExportDataByYear(today));
                response.put("trendData", getTrendDataByYear(today));

                List<String> labels = new ArrayList<>();
                for (int i = 1; i <= 12; i++) {
                    labels.add("Tháng " + i);
                }
                response.put("labels", labels);
            }

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    private List<Long> getImportDataByDay(LocalDate date) {
        return Collections.singletonList(
                safeLong(importDetailRepository.findTotalImportedQuantityByDate(date))
        );
    }

    private List<Long> getExportDataByDay(LocalDate date) {
        return Collections.singletonList(
                safeLong(exportOrderRepository.findTotalExportedQuantityByDate(date))
        );
    }

    private List<Long> getTrendDataByDay(LocalDate date) {
        return Collections.singletonList(
                safeLong(importDetailRepository.findTotalImportedQuantityByDate(date))
                + safeLong(exportOrderRepository.findTotalExportedQuantityByDate(date))
        );
    }

    private List<Long> getImportDataByMonth(LocalDate date) {
        List<Long> data = new ArrayList<>();
        int daysInMonth = date.lengthOfMonth();
        for (int i = 1; i <= daysInMonth; i++) {
            LocalDate day = LocalDate.of(date.getYear(), date.getMonth(), i);
            data.add(safeLong(importDetailRepository.findTotalImportedQuantityByDate(day)));
        }
        return data;
    }

    private List<Long> getExportDataByMonth(LocalDate date) {
        List<Long> data = new ArrayList<>();
        int daysInMonth = date.lengthOfMonth();
        for (int i = 1; i <= daysInMonth; i++) {
            LocalDate day = LocalDate.of(date.getYear(), date.getMonth(), i);
            data.add(safeLong(exportOrderRepository.findTotalExportedQuantityByDate(day)));
        }
        return data;
    }

    private List<Long> getTrendDataByMonth(LocalDate date) {
        List<Long> data = new ArrayList<>();
        int daysInMonth = date.lengthOfMonth();
        for (int i = 1; i <= daysInMonth; i++) {
            LocalDate day = LocalDate.of(date.getYear(), date.getMonth(), i);
            long importQty = safeLong(importDetailRepository.findTotalImportedQuantityByDate(day));
            long exportQty = safeLong(exportOrderRepository.findTotalExportedQuantityByDate(day));
            data.add(importQty + exportQty);
        }
        return data;
    }

    private List<Long> getImportDataByYear(LocalDate date) {
        List<Long> data = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            LocalDate monthStart = LocalDate.of(date.getYear(), month, 1);
            LocalDate monthEnd = monthStart.plusMonths(1);
            data.add(safeLong(importDetailRepository.findTotalImportedQuantityBetween(
                    monthStart, monthEnd
            )));
        }
        return data;
    }

    private List<Long> getExportDataByYear(LocalDate date) {
        List<Long> data = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            LocalDate monthStart = LocalDate.of(date.getYear(), month, 1);
            LocalDate monthEnd = monthStart.plusMonths(1);
            LocalDateTime monthStartDT = monthStart.atStartOfDay();
            LocalDateTime monthEndDT = monthEnd.atStartOfDay();
            data.add(safeLong(exportOrderRepository.findTotalExportedQuantityBetween(
                    monthStartDT, monthEndDT
            )));
        }
        return data;
    }

    private List<Long> getTrendDataByYear(LocalDate date) {
        List<Long> data = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            LocalDate monthStart = LocalDate.of(date.getYear(), month, 1);
            LocalDate monthEnd = monthStart.plusMonths(1);
            LocalDateTime monthStartDT = monthStart.atStartOfDay();
            LocalDateTime monthEndDT = monthEnd.atStartOfDay();
            long importQty = safeLong(importDetailRepository.findTotalImportedQuantityBetween(
                    monthStart, monthEnd
            ));
            long exportQty = safeLong(exportOrderRepository.findTotalExportedQuantityBetween(
                    monthStartDT, monthEndDT
            ));
            data.add(importQty + exportQty);
        }
        return data;
    }

    private void addWeatherData(Model model) {
        try {
            OpenMeteoResponse response = weatherService.getCurrentWeather();
            OpenMeteoResponse.Current current = response != null ? response.getCurrent() : null;

            if (current == null) {
                model.addAttribute("weatherAvailable", false);
                return;
            }

            double temperature = current.getTemperature_2m() != null ? current.getTemperature_2m() : 0.0;
            double humidity = current.getRelative_humidity_2m() != null ? current.getRelative_humidity_2m() : 0.0;
            double rain = current.getRain() != null ? current.getRain() : 0.0;
            Integer weatherCode = current.getWeather_code();
            String condition = weatherService.getWeatherCondition(weatherCode);
            boolean rainAlert = rain > 0
                    || (condition != null && condition.toLowerCase().contains("rain"));

            model.addAttribute("weatherAvailable", true);
            model.addAttribute("temperature", temperature);
            model.addAttribute("humidity", humidity);
            model.addAttribute("rain", rain);
            model.addAttribute("weatherCondition", condition);
            model.addAttribute("rainAlert", rainAlert);
            model.addAttribute("storageSuggestion", buildStorageSuggestion(temperature, humidity, rainAlert));
        } catch (Exception ex) {
            model.addAttribute("weatherAvailable", false);
        }
    }

    private String buildStorageSuggestion(double temperature, double humidity, boolean rainAlert) {
        if (rainAlert && humidity >= 75) {
            return "Do mua va do am cao: uu tien hut am, dong kin cua kho va ke cao hang hoa cach nen.";
        }
        if (rainAlert) {
            return "Co mua: kiem tra mai kho, khu vuc sat cua va bo tri pallet de tranh tham nuoc.";
        }
        if (humidity >= 75) {
            return "Do am cao: tang thong gio, su dung tui/chung hut am va theo doi hang de tranh moc.";
        }
        if (temperature >= 34) {
            return "Nhiet do cao: tranh anh nang truc tiep, giu kho thoang va kiem tra chat luong bao bi.";
        }
        return "Dieu kien on dinh: duy tri thong gio dinh ky va theo doi nhiet do/do am hang ngay.";
    }

    private boolean hasAnyRole(Authentication authentication, String... roles) {
        if (authentication == null || authentication.getAuthorities() == null) {
            return false;
        }
        for (String role : roles) {
            boolean matched = authentication.getAuthorities().stream()
                    .anyMatch(a -> role.equalsIgnoreCase(a.getAuthority()));
            if (matched) {
                return true;
            }
        }
        return false;
    }

    private long safeLong(Long value) {
        return value != null ? value : 0L;
    }
}

