package com.cereal_management.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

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

import com.cereal_management.dto.InventoryExpiryAlertView;
import com.cereal_management.dto.InventorySnapshotAggregate;
import com.cereal_management.dto.OpenMeteoResponse;
import com.cereal_management.model.Notification;
import com.cereal_management.model.NotificationType;
import com.cereal_management.model.Warehouse;
import com.cereal_management.repository.ExportOrderRepository;
import com.cereal_management.repository.ImportDetailRepository;
import com.cereal_management.repository.InventoryBatchRepository;
import com.cereal_management.repository.NotificationRepository;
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
    private InventoryBatchRepository inventoryBatchRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private WeatherService weatherService;

    private static final int EXPIRY_LOOKAHEAD_DAYS = 14;

    @GetMapping("dashboard")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','PARTNER')")
    public String dashboard(Model model, Authentication authentication) {
        model.addAttribute("title", "Dashboard vận hành");
        addWeatherData(model);
        addOperationsDashboardData(model, authentication);
        return "dashboard";
    }

    @GetMapping("report")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    public String report(Model model) {
        model.addAttribute("title", "Báo cáo và thống kê");
        addWeatherData(model);
        return "report";
    }

    @GetMapping("api/report/chart-data")
    @PreAuthorize("hasRole('WAREHOUSE_MANAGER')")
    @ResponseBody
    public ResponseEntity<?> getReportChartData(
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

    private void addOperationsDashboardData(Model model, Authentication authentication) {
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.minusDays(29);
        LocalDate weekStart = today.minusDays(6);

        List<Warehouse> warehouses = warehouseRepository.findAll();
        List<InventorySnapshotAggregate> aggregates = inventoryBatchRepository.aggregateQuantityByProductAndWarehouse();
        List<InventoryExpiryAlertView> expiryAlerts = inventoryBatchRepository.findExpiryAlerts(
                today,
                today.plusDays(EXPIRY_LOOKAHEAD_DAYS),
                6
        );
        if (expiryAlerts == null || expiryAlerts.isEmpty()) {
            expiryAlerts = buildTestExpiryAlerts(today);
        }
        List<String> dashboardRoles = resolveDashboardRoles(authentication);
        List<Notification> openNotifications = notificationRepository.filterForRoles(
                today.minusDays(14),
                today,
                null,
                "OPEN",
                dashboardRoles
        );
        List<Notification> criticalNotifications = notificationRepository.filterForRoles(
                today.minusDays(30),
                today,
                NotificationType.CRITICAL,
                "OPEN",
                dashboardRoles
        );

        Map<Long, Long> quantityByWarehouse = new HashMap<>();
        long totalInventory = 0L;
        int occupiedWarehouses = 0;
        Set<Long> occupiedWarehouseIds = new LinkedHashSet<>();
        for (InventorySnapshotAggregate aggregate : aggregates) {
            long qty = safeLong(aggregate.getTotalQuantity());
            quantityByWarehouse.merge(aggregate.getWarehouseId(), qty, Long::sum);
            totalInventory += qty;
            if (qty > 0 && occupiedWarehouseIds.add(aggregate.getWarehouseId())) {
                occupiedWarehouses++;
            }
        }

        Map<String, Long> expiryByWarehouse = new HashMap<>();
        for (InventoryExpiryAlertView alert : expiryAlerts) {
            expiryByWarehouse.merge(alert.getWarehouseName(), 1L, Long::sum);
        }

        long completedImport30Days = safeLong(importDetailRepository.findTotalCompletedImportedQuantityBetween(
                monthStart,
                today.plusDays(1)
        ));
        long completedExport30Days = safeLong(exportOrderRepository.findTotalCompletedExportedQuantityBetween(
                monthStart,
                today.plusDays(1)
        ));
        long completedImport7Days = safeLong(importDetailRepository.findTotalCompletedImportedQuantityBetween(
                weekStart,
                today.plusDays(1)
        ));
        long completedExport7Days = safeLong(exportOrderRepository.findTotalCompletedExportedQuantityBetween(
                weekStart,
                today.plusDays(1)
        ));

        long balance30Days = completedImport30Days - completedExport30Days;
        long movement30Days = completedImport30Days + completedExport30Days;
        int importShare = movement30Days == 0 ? 50 : (int) Math.round(completedImport30Days * 100.0 / movement30Days);
        int exportShare = 100 - importShare;

        boolean rainAlert = Boolean.TRUE.equals(model.getAttribute("rainAlert"));
        long operationalWarehouses = warehouses.stream().filter(w -> isOperationalStatus(w.getStatus())).count();

        model.addAttribute("heroSummary", buildHeroSummary(
                warehouses.size(),
                operationalWarehouses,
                totalInventory,
                openNotifications.size(),
                criticalNotifications.size(),
                expiryAlerts.size()
        ));
        model.addAttribute("movementSummary", buildMovementSummary(
                completedImport7Days,
                completedExport7Days,
                completedImport30Days,
                completedExport30Days,
                balance30Days,
                importShare,
                exportShare
        ));
        model.addAttribute("warehouseSpotlights", buildWarehouseSpotlights(
                warehouses,
                quantityByWarehouse,
                expiryByWarehouse,
                rainAlert
        ));
        model.addAttribute("expiryAlerts", expiryAlerts);
    }

    private List<InventoryExpiryAlertView> buildTestExpiryAlerts(LocalDate today) {
        List<InventoryExpiryAlertView> alerts = new ArrayList<>();
        alerts.add(new SimpleExpiryAlert(
                "Kho Hà Nội",
                "GAO-THOM-01",
                "Gạo thơm Jasmine",
                "BATCH-HN-0328",
                820,
                today.plusDays(3)
        ));
        alerts.add(new SimpleExpiryAlert(
                "Kho Đà Nẵng",
                "BAP-DO-02",
                "Bắp đỏ sấy",
                "BATCH-DN-0412",
                460,
                today.plusDays(7)
        ));
        alerts.add(new SimpleExpiryAlert(
                "Kho Cần Thơ",
                "MI-YEN-03",
                "Mì yến mạch",
                "BATCH-CT-0510",
                250,
                today.plusDays(11)
        ));
        return alerts;
    }

    private List<SummaryMetric> buildHeroSummary(
            int warehouseCount,
            long operationalWarehouses,
            long totalInventory,
            int openNotifications,
            int criticalNotifications,
            int expiryAlerts
    ) {
        List<SummaryMetric> metrics = new ArrayList<>();
        metrics.add(new SummaryMetric("Kho đang quản lý", String.valueOf(warehouseCount), operationalWarehouses + " kho đang sẵn sàng vận hành", "navy"));
        metrics.add(new SummaryMetric("Tồn kho khả dụng", formatQuantity(totalInventory), "Khối lượng hàng có thể điều phối ngay", "teal"));
        metrics.add(new SummaryMetric("Cảnh báo mở", String.valueOf(openNotifications), criticalNotifications + " cảnh báo cần ưu tiên", "amber"));
        metrics.add(new SummaryMetric("Lô cận hạn", String.valueOf(expiryAlerts), "Theo dõi trong " + EXPIRY_LOOKAHEAD_DAYS + " ngày tới", "rose"));
        return metrics;
    }

    private MovementSummary buildMovementSummary(
            long import7Days,
            long export7Days,
            long import30Days,
            long export30Days,
            long balance30Days,
            int importShare,
            int exportShare
    ) {
        String directionTitle;
        String directionNote;
        String tone;
        if (balance30Days > 0) {
            directionTitle = "Đầu vào đang mạnh hơn đầu ra";
            directionNote = "Nên rà soát xuất kho và vị trí chứa để tránh dồn hàng.";
            tone = "teal";
        } else if (balance30Days < 0) {
            directionTitle = "Đầu ra đang vượt đầu vào";
            directionNote = "Ưu tiên kế hoạch nhập kho hoặc điều phối lại dự trữ an toàn.";
            tone = "rose";
        } else {
            directionTitle = "Nhập và xuất đang khá cân bằng";
            directionNote = "Có thể tập trung xử lý chất lượng và tối ưu vòng quay.";
            tone = "navy";
        }

        return new MovementSummary(
                formatQuantity(import7Days),
                formatQuantity(export7Days),
                formatQuantity(import30Days),
                formatQuantity(export30Days),
                formatSignedQuantity(balance30Days),
                importShare,
                exportShare,
                directionTitle,
                directionNote,
                tone
        );
    }

    private List<WarehouseSpotlight> buildWarehouseSpotlights(
            List<Warehouse> warehouses,
            Map<Long, Long> quantityByWarehouse,
            Map<String, Long> expiryByWarehouse,
            boolean rainAlert
    ) {
        List<WarehouseSpotlight> items = new ArrayList<>();
        for (Warehouse warehouse : warehouses) {
            long quantity = quantityByWarehouse.getOrDefault(warehouse.getWarehouseId(), 0L);
            long expiryCount = expiryByWarehouse.getOrDefault(warehouse.getWarehouseName(), 0L);
            String tone = resolveWarehouseTone(warehouse.getStatus(), quantity, expiryCount);
            String statusLabel = normalizeWarehouseStatus(warehouse.getStatus());
            String conditionLabel = warehouse.getConditionType() == null || warehouse.getConditionType().isBlank()
                    ? "Điều kiện thường"
                    : warehouse.getConditionType();
            String actionHint = buildWarehouseActionHint(quantity, expiryCount, rainAlert, warehouse.getStatus());

            items.add(new WarehouseSpotlight(
                    warehouse.getWarehouseName(),
                    warehouse.getAddress(),
                    statusLabel,
                    conditionLabel,
                    formatQuantity(quantity),
                    expiryCount + " lô cần theo dõi hạn dùng",
                    actionHint,
                    tone
            ));
        }
        items.sort(Comparator.comparingInt(WarehouseSpotlight::getPriority));
        return items;
    }

    private List<String> resolveDashboardRoles(Authentication authentication) {
        Set<String> roles = new LinkedHashSet<>();
        if (authentication != null && authentication.getAuthorities() != null) {
            authentication.getAuthorities().forEach(authority -> {
                if (authority == null || authority.getAuthority() == null) {
                    return;
                }
                String raw = authority.getAuthority();
                roles.add(raw);
                if (raw.startsWith("ROLE_")) {
                    roles.add(raw.substring(5));
                }
            });
        }
        if (roles.isEmpty()) {
            roles.add("ALL");
        }
        return new ArrayList<>(roles);
    }

    private boolean isOperationalStatus(String status) {
        if (status == null || status.isBlank()) {
            return true;
        }
        String normalized = status.trim().toLowerCase(Locale.ROOT);
        return !normalized.contains("inactive")
                && !normalized.contains("closed")
                && !normalized.contains("maintenance");
    }

    private String normalizeWarehouseStatus(String status) {
        if (status == null || status.isBlank()) {
            return "Đang vận hành";
        }
        String normalized = status.trim().toLowerCase(Locale.ROOT);
        if (normalized.contains("inactive") || normalized.contains("closed")) {
            return "Tạm ngưng";
        }
        if (normalized.contains("maintenance")) {
            return "Bảo trì";
        }
        if (normalized.contains("active")) {
            return "Đang vận hành";
        }
        return status;
    }

    private String resolveWarehouseTone(String status, long quantity, long expiryCount) {
        if (!isOperationalStatus(status)) {
            return "slate";
        }
        if (expiryCount > 0) {
            return "rose";
        }
        if (quantity <= 0) {
            return "amber";
        }
        return "teal";
    }

    private String buildWarehouseActionHint(long quantity, long expiryCount, boolean rainAlert, String status) {
        if (!isOperationalStatus(status)) {
            return "Kho này đang không ở trạng thái vận hành đầy đủ, nên rà soát vị trí và kế hoạch điều phối trước khi nhập xuất.";
        }
        if (expiryCount > 0) {
            return "Có lô cận hạn, nên ưu tiên kiểm tra Tồn kho và điều hướng xuất trước để tránh ứ đọng.";
        }
        if (quantity <= 0) {
            return "Kho đang thiếu lượng hàng hữu dụng, nên cân nhắc dùng Nhập kho để bổ sung nguồn cung.";
        }
        if (rainAlert) {
            return "Thời tiết đang nhạy cảm, nên kiểm tra vị trí chứa và các khu vực gần cửa hoặc mái kho.";
        }
        return "Kho đang ổn, có thể tập trung tối ưu tốc độ xuất và vòng quay hàng.";
    }

    private String formatQuantity(long quantity) {
        return String.format(Locale.US, "%,d kg", quantity);
    }

    private String formatSignedQuantity(long quantity) {
        if (quantity > 0) {
            return "+" + formatQuantity(quantity);
        }
        if (quantity < 0) {
            return "-" + formatQuantity(Math.abs(quantity));
        }
        return formatQuantity(0);
    }

    private List<Long> getImportDataByDay(LocalDate date) {
        return Collections.singletonList(
                safeLong(importDetailRepository.findTotalCompletedImportedQuantityByDate(date))
        );
    }

    private List<Long> getExportDataByDay(LocalDate date) {
        return Collections.singletonList(
                safeLong(exportOrderRepository.findTotalCompletedExportedQuantityByDate(date))
        );
    }

    private List<Long> getTrendDataByDay(LocalDate date) {
        return Collections.singletonList(
                safeLong(importDetailRepository.findTotalCompletedImportedQuantityByDate(date))
                + safeLong(exportOrderRepository.findTotalCompletedExportedQuantityByDate(date))
        );
    }

    private List<Long> getImportDataByMonth(LocalDate date) {
        List<Long> data = new ArrayList<>();
        int daysInMonth = date.lengthOfMonth();
        for (int i = 1; i <= daysInMonth; i++) {
            LocalDate day = LocalDate.of(date.getYear(), date.getMonth(), i);
            data.add(safeLong(importDetailRepository.findTotalCompletedImportedQuantityByDate(day)));
        }
        return data;
    }

    private List<Long> getExportDataByMonth(LocalDate date) {
        List<Long> data = new ArrayList<>();
        int daysInMonth = date.lengthOfMonth();
        for (int i = 1; i <= daysInMonth; i++) {
            LocalDate day = LocalDate.of(date.getYear(), date.getMonth(), i);
            data.add(safeLong(exportOrderRepository.findTotalCompletedExportedQuantityByDate(day)));
        }
        return data;
    }

    private List<Long> getTrendDataByMonth(LocalDate date) {
        List<Long> data = new ArrayList<>();
        int daysInMonth = date.lengthOfMonth();
        for (int i = 1; i <= daysInMonth; i++) {
            LocalDate day = LocalDate.of(date.getYear(), date.getMonth(), i);
            long importQty = safeLong(importDetailRepository.findTotalCompletedImportedQuantityByDate(day));
            long exportQty = safeLong(exportOrderRepository.findTotalCompletedExportedQuantityByDate(day));
            data.add(importQty + exportQty);
        }
        return data;
    }

    private List<Long> getImportDataByYear(LocalDate date) {
        List<Long> data = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            LocalDate monthStart = LocalDate.of(date.getYear(), month, 1);
            LocalDate monthEnd = monthStart.plusMonths(1);
            data.add(safeLong(importDetailRepository.findTotalCompletedImportedQuantityBetween(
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
            data.add(safeLong(exportOrderRepository.findTotalCompletedExportedQuantityBetween(
                    monthStart, monthEnd
            )));
        }
        return data;
    }

    private List<Long> getTrendDataByYear(LocalDate date) {
        List<Long> data = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            LocalDate monthStart = LocalDate.of(date.getYear(), month, 1);
            LocalDate monthEnd = monthStart.plusMonths(1);
            long importQty = safeLong(importDetailRepository.findTotalCompletedImportedQuantityBetween(
                    monthStart, monthEnd
            ));
            long exportQty = safeLong(exportOrderRepository.findTotalCompletedExportedQuantityBetween(
                    monthStart, monthEnd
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

    public static class SummaryMetric {
        private final String label;
        private final String value;
        private final String detail;
        private final String tone;

        public SummaryMetric(String label, String value, String detail, String tone) {
            this.label = label;
            this.value = value;
            this.detail = detail;
            this.tone = tone;
        }

        public String getLabel() { return label; }
        public String getValue() { return value; }
        public String getDetail() { return detail; }
        public String getTone() { return tone; }
    }

    public static class MovementSummary {
        private final String import7Days;
        private final String export7Days;
        private final String import30Days;
        private final String export30Days;
        private final String balance30Days;
        private final int importShare;
        private final int exportShare;
        private final String directionTitle;
        private final String directionNote;
        private final String tone;

        public MovementSummary(String import7Days, String export7Days, String import30Days, String export30Days,
                               String balance30Days, int importShare, int exportShare,
                               String directionTitle, String directionNote, String tone) {
            this.import7Days = import7Days;
            this.export7Days = export7Days;
            this.import30Days = import30Days;
            this.export30Days = export30Days;
            this.balance30Days = balance30Days;
            this.importShare = importShare;
            this.exportShare = exportShare;
            this.directionTitle = directionTitle;
            this.directionNote = directionNote;
            this.tone = tone;
        }

        public String getImport7Days() { return import7Days; }
        public String getExport7Days() { return export7Days; }
        public String getImport30Days() { return import30Days; }
        public String getExport30Days() { return export30Days; }
        public String getBalance30Days() { return balance30Days; }
        public int getImportShare() { return importShare; }
        public int getExportShare() { return exportShare; }
        public String getDirectionTitle() { return directionTitle; }
        public String getDirectionNote() { return directionNote; }
        public String getTone() { return tone; }
    }

    public static class WarehouseSpotlight {
        private final String warehouseName;
        private final String address;
        private final String status;
        private final String conditionType;
        private final String inventory;
        private final String alertSummary;
        private final String actionHint;
        private final String tone;
        private final int priority;

        public WarehouseSpotlight(String warehouseName, String address, String status, String conditionType,
                                  String inventory, String alertSummary, String actionHint, String tone) {
            this.warehouseName = warehouseName;
            this.address = address;
            this.status = status;
            this.conditionType = conditionType;
            this.inventory = inventory;
            this.alertSummary = alertSummary;
            this.actionHint = actionHint;
            this.tone = tone;
            this.priority = "rose".equals(tone) ? 0 : ("amber".equals(tone) ? 1 : ("slate".equals(tone) ? 2 : 3));
        }

        public String getWarehouseName() { return warehouseName; }
        public String getAddress() { return address; }
        public String getStatus() { return status; }
        public String getConditionType() { return conditionType; }
        public String getInventory() { return inventory; }
        public String getAlertSummary() { return alertSummary; }
        public String getActionHint() { return actionHint; }
        public String getTone() { return tone; }
        public int getPriority() { return priority; }
    }

    private static class SimpleExpiryAlert implements InventoryExpiryAlertView {
        private final String warehouseName;
        private final String productCode;
        private final String productName;
        private final String batchCode;
        private final Integer quantity;
        private final LocalDate expiryDate;

        private SimpleExpiryAlert(String warehouseName, String productCode, String productName,
                                  String batchCode, Integer quantity, LocalDate expiryDate) {
            this.warehouseName = warehouseName;
            this.productCode = productCode;
            this.productName = productName;
            this.batchCode = batchCode;
            this.quantity = quantity;
            this.expiryDate = expiryDate;
        }

        @Override
        public String getWarehouseName() { return warehouseName; }

        @Override
        public String getProductCode() { return productCode; }

        @Override
        public String getProductName() { return productName; }

        @Override
        public String getBatchCode() { return batchCode; }

        @Override
        public Integer getQuantity() { return quantity; }

        @Override
        public LocalDate getExpiryDate() { return expiryDate; }
    }

}

