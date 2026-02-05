package com.cereal_management.service;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.cereal_management.model.ClimateZone;
import com.cereal_management.model.WeatherData;
import com.cereal_management.repository.ClimateZoneRepository;
import com.cereal_management.repository.WeatherDataRepository;

/**
 * Scheduled task để tự động kiểm tra thời tiết và tạo notification cảnh báo
 */
@Component
public class WeatherAlertScheduler {

    private static final Logger logger = LoggerFactory.getLogger(WeatherAlertScheduler.class);

    @Autowired
    private WeatherService weatherService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private ClimateZoneRepository climateZoneRepository;

    @Autowired
    private WeatherDataRepository weatherDataRepository;

    // Tọa độ mặc định cho các vùng khí hậu (có thể mở rộng sau)
    // Hà Nội: 21.03, 105.85
    // TP.HCM: 10.76, 106.66
    private static final double DEFAULT_LATITUDE = 21.03;
    private static final double DEFAULT_LONGITUDE = 105.85;

    /**
     * Chạy mỗi giờ để kiểm tra thời tiết và tạo cảnh báo nếu cần
     */
    @Scheduled(fixedRate = 3600000) // 1 giờ = 3600000 milliseconds
    public void checkWeatherAndCreateAlerts() {
        logger.info("Bắt đầu kiểm tra thời tiết và tạo cảnh báo...");

        try {
            // Lấy danh sách tất cả các vùng khí hậu
            List<ClimateZone> climateZones = climateZoneRepository.findAll();

            if (climateZones.isEmpty()) {
                // Nếu không có vùng khí hậu, sử dụng vùng mặc định (Hà Nội)
                checkAndCreateAlertForZone(null, DEFAULT_LATITUDE, DEFAULT_LONGITUDE);
            } else {
                // Kiểm tra cho từng vùng khí hậu
                for (ClimateZone zone : climateZones) {
                    // TODO: Lấy tọa độ thực tế từ zone nếu có
                    // Hiện tại sử dụng tọa độ mặc định
                    checkAndCreateAlertForZone(zone.getClimateZoneId(), DEFAULT_LATITUDE, DEFAULT_LONGITUDE);
                }
            }

            logger.info("Hoàn thành kiểm tra thời tiết và tạo cảnh báo.");
        } catch (Exception e) {
            logger.error("Lỗi khi kiểm tra thời tiết và tạo cảnh báo: ", e);
        }
    }

    /**
     * Kiểm tra thời tiết cho một vùng khí hậu và tạo cảnh báo nếu cần
     * @param climateZoneId ID của vùng khí hậu (null nếu không có)
     * @param latitude Vĩ độ
     * @param longitude Kinh độ
     */
    private void checkAndCreateAlertForZone(Long climateZoneId, double latitude, double longitude) {
        try {
            // Kiểm tra xem climate zone có tồn tại không
            Long zoneIdToUse = climateZoneId;
            if (zoneIdToUse == null || !climateZoneRepository.existsById(zoneIdToUse)) {
                // Nếu không có zone nào, tạo zone mặc định hoặc bỏ qua
                List<ClimateZone> allZones = climateZoneRepository.findAll();
                if (allZones.isEmpty()) {
                    logger.warn("Không có vùng khí hậu nào trong database. Bỏ qua việc lưu dữ liệu thời tiết.");
                    return;
                }
                // Sử dụng zone đầu tiên
                zoneIdToUse = allZones.get(0).getClimateZoneId();
            }
            
            // Lấy và lưu dữ liệu thời tiết mới nhất
            WeatherData weatherData = weatherService.fetchAndSaveWeatherData(
                zoneIdToUse,
                latitude, 
                longitude
            );

            logger.info("Đã lưu dữ liệu thời tiết: Nhiệt độ={}°C, Độ ẩm={}%, Điều kiện={}",
                weatherData.getTemperature(),
                weatherData.getHumidity(),
                weatherData.getWeatherCondition()
            );

            // Kiểm tra xem có cần cảnh báo không
            if (weatherService.shouldAlert(weatherData)) {
                // Kiểm tra xem đã có notification cảnh báo gần đây chưa (trong vòng 1 giờ)
                LocalDateTime oneHourAgo = LocalDateTime.now().minusHours(1);
                List<WeatherData> recentAlerts = weatherDataRepository.findByRecordedAtAfter(oneHourAgo);
                
                // Chỉ tạo notification nếu chưa có cảnh báo gần đây
                boolean hasRecentAlert = recentAlerts.stream()
                    .anyMatch(wd -> weatherService.shouldAlert(wd));

                if (!hasRecentAlert) {
                    // Tạo notification cảnh báo
                    notificationService.createWeatherAlert(
                        weatherData.getHumidity(),
                        weatherData.getWeatherCondition()
                    );
                    
                    logger.warn("Đã tạo cảnh báo thời tiết: Độ ẩm={}%, Điều kiện={}",
                        weatherData.getHumidity(),
                        weatherData.getWeatherCondition()
                    );
                } else {
                    logger.info("Đã có cảnh báo gần đây, bỏ qua việc tạo notification mới.");
                }
            } else {
                logger.info("Điều kiện thời tiết bình thường, không cần cảnh báo.");
            }
        } catch (Exception e) {
            logger.error("Lỗi khi kiểm tra thời tiết cho vùng khí hậu {}: ", climateZoneId, e);
        }
    }
}
