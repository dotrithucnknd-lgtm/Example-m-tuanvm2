package com.cereal_management.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cereal_management.dto.OpenMeteoResponse;
import com.cereal_management.model.WeatherData;
import com.cereal_management.service.WeatherService;

@RestController("/weather")
public class WeatherController {

    @Autowired
    private WeatherService weatherService;

    /**
     * Lấy dữ liệu thời tiết hiện tại
     * @param latitude Vĩ độ (tùy chọn, mặc định Hà Nội)
     * @param longitude Kinh độ (tùy chọn, mặc định Hà Nội)
     * @return Dữ liệu thời tiết từ API
     */
    @GetMapping("/weather")
    public OpenMeteoResponse getWeather(
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude
    ) {
        if (latitude != null && longitude != null) {
            return weatherService.getCurrentWeather(latitude, longitude);
        }
        return weatherService.getCurrentWeather();
    }

    /**
     * Lấy nhiệt độ hiện tại (API cũ để tương thích)
     */
    @GetMapping("/weather/temperature")
    public double getTemperature() {
        OpenMeteoResponse response = weatherService.getCurrentWeather();
        if (response != null && response.getCurrent() != null) {
            Double temp = response.getCurrent().getTemperature_2m();
            return temp != null ? temp : 0.0;
        }
        return 0.0;
    }

    /**
     * Lấy và lưu dữ liệu thời tiết vào database
     * @param climateZoneId ID của vùng khí hậu
     * @param latitude Vĩ độ
     * @param longitude Kinh độ
     * @return WeatherData đã lưu
     */
    @GetMapping("/weather/fetch")
    public WeatherData fetchAndSaveWeather(
            @RequestParam(required = false, defaultValue = "1") Long climateZoneId,
            @RequestParam(required = false, defaultValue = "21.03") Double latitude,
            @RequestParam(required = false, defaultValue = "105.85") Double longitude
    ) {
        return weatherService.fetchAndSaveWeatherData(climateZoneId, latitude, longitude);
    }
}
