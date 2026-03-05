package com.cereal_management.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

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

    @GetMapping("dashboard")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','PARTNER')")
    public String dashboard(Model model, Authentication authentication) {
        model.addAttribute("title", "Bang Dieu Khien");
        model.addAttribute("warehouses", warehouseRepository.findAll());

        boolean canViewAnalytics = hasAnyRole(authentication, "ROLE_ADMIN", "ROLE_WAREHOUSE_MANAGER");
        model.addAttribute("canViewAnalytics", canViewAnalytics);

        addWeatherData(model);

        if (canViewAnalytics) {
            addImportExportSummary(model);
        }

        return "dashboard";
    }

    private void addImportExportSummary(Model model) {
        LocalDate today = LocalDate.now();
        LocalDate firstDayOfMonth = today.withDayOfMonth(1);
        LocalDate firstDayOfNextMonth = firstDayOfMonth.plusMonths(1);

        LocalDateTime monthStartDateTime = firstDayOfMonth.atStartOfDay();
        LocalDateTime nextMonthStartDateTime = firstDayOfNextMonth.atStartOfDay();

        model.addAttribute("importTotalToday", safeLong(importDetailRepository.findTotalImportedQuantityByDate(today)));
        model.addAttribute(
                "importTotalMonth",
                safeLong(importDetailRepository.findTotalImportedQuantityBetween(firstDayOfMonth, firstDayOfNextMonth))
        );
        model.addAttribute("exportTotalToday", safeLong(exportOrderRepository.findTotalExportedQuantityByDate(today)));
        model.addAttribute(
                "exportTotalMonth",
                safeLong(exportOrderRepository.findTotalExportedQuantityBetween(monthStartDateTime, nextMonthStartDateTime))
        );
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


