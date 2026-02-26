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

@Component
public class WeatherAlertScheduler {

    private static final Logger logger = LoggerFactory.getLogger(WeatherAlertScheduler.class);

    private static final double DEFAULT_LATITUDE = 21.03;
    private static final double DEFAULT_LONGITUDE = 105.85;

    @Autowired
    private WeatherService weatherService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private ClimateZoneRepository climateZoneRepository;

    @Scheduled(fixedRate = 3600000) // 1 hour
    public void checkWeatherAndCreateAlerts() {
        logger.info("Start weather check and notification generation");
        try {
            List<ClimateZone> climateZones = climateZoneRepository.findAll();
            if (climateZones.isEmpty()) {
                checkAndCreateAlertForZone(null, DEFAULT_LATITUDE, DEFAULT_LONGITUDE);
            } else {
                for (ClimateZone zone : climateZones) {
                    checkAndCreateAlertForZone(zone.getClimateZoneId(), DEFAULT_LATITUDE, DEFAULT_LONGITUDE);
                }
            }
            logger.info("Finish weather check and notification generation");
        } catch (Exception e) {
            logger.error("Error during weather check and notification generation", e);
        }
    }

    private void checkAndCreateAlertForZone(Long climateZoneId, double latitude, double longitude) {
        try {
            Long zoneIdToUse = climateZoneId;
            if (zoneIdToUse == null || !climateZoneRepository.existsById(zoneIdToUse)) {
                List<ClimateZone> allZones = climateZoneRepository.findAll();
                if (allZones.isEmpty()) {
                    logger.warn("No climate zone found. Skip weather persistence.");
                    return;
                }
                zoneIdToUse = allZones.get(0).getClimateZoneId();
            }

            WeatherData weatherData = weatherService.fetchAndSaveWeatherData(
                    zoneIdToUse,
                    latitude,
                    longitude
            );

            logger.info(
                    "Saved weather data: temp={}C, humidity={}%, condition={}",
                    weatherData.getTemperature(),
                    weatherData.getHumidity(),
                    weatherData.getWeatherCondition()
            );

            if (!weatherService.shouldAlert(weatherData)) {
                logger.info("Weather is normal, no alert needed.");
                return;
            }

            LocalDateTime oneHourAgo = LocalDateTime.now().minusHours(1);
            boolean hasRecentAlert = notificationService.hasRecentWeatherAlert(oneHourAgo);
            if (hasRecentAlert) {
                logger.info("Recent weather alert already exists. Skip creating a new one.");
                return;
            }

            notificationService.createWeatherAlert(
                    weatherData.getHumidity() == null ? 0.0 : weatherData.getHumidity(),
                    weatherData.getWeatherCondition() == null ? "unknown weather" : weatherData.getWeatherCondition()
            );
            logger.warn(
                    "Created weather alert notification: humidity={}%, condition={}",
                    weatherData.getHumidity(),
                    weatherData.getWeatherCondition()
            );
        } catch (Exception e) {
            logger.error("Error checking weather for climate zone {}", climateZoneId, e);
        }
    }
}
