package com.cereal_management.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.cereal_management.dto.OpenMeteoResponse;
import com.cereal_management.model.WeatherData;
import com.cereal_management.repository.ClimateZoneRepository;
import com.cereal_management.repository.WeatherDataRepository;

@Service
public class WeatherService {

    private final RestTemplate restTemplate = new RestTemplate();

    @Autowired
    private WeatherDataRepository weatherDataRepository;

    @Autowired
    private ClimateZoneRepository climateZoneRepository;

    /**
     * Lấy dữ liệu thời tiết hiện tại từ Open-Meteo API
     *
     * @param latitude Vĩ độ
     * @param longitude Kinh độ
     * @return OpenMeteoResponse chứa dữ liệu thời tiết
     */
    public OpenMeteoResponse getCurrentWeather(double latitude, double longitude) {
        String url = String.format(
                "https://api.open-meteo.com/v1/forecast"
                + "?latitude=%.2f&longitude=%.2f"
                + "&current=temperature_2m,relative_humidity_2m,rain,weather_code"
                + "&timezone=Asia/Ho_Chi_Minh",
                latitude, longitude
        );

        return restTemplate.getForObject(url, OpenMeteoResponse.class);
    }

    /**
     * Lấy dữ liệu thời tiết cho Hà Nội (mặc định)
     */
    public OpenMeteoResponse getCurrentWeather() {
        return getCurrentWeather(21.03, 105.85);
    }

    /**
     * Lưu dữ liệu thời tiết vào database
     *
     * @param climateZoneId ID của vùng khí hậu
     * @param latitude Vĩ độ
     * @param longitude Kinh độ
     * @return WeatherData đã lưu
     */
    public WeatherData fetchAndSaveWeatherData(Long climateZoneId, double latitude, double longitude) {
        OpenMeteoResponse response = getCurrentWeather(latitude, longitude);

        if (response == null || response.getCurrent() == null) {
            throw new RuntimeException("Không thể lấy dữ liệu thời tiết từ API");
        }

        OpenMeteoResponse.Current current = response.getCurrent();

        // Xác định điều kiện thời tiết từ weather_code
        String weatherCondition = getWeatherCondition(current.getWeather_code());

        WeatherData weatherData = new WeatherData(
                climateZoneId,
                current.getTemperature_2m(),
                current.getRelative_humidity_2m(),
                weatherCondition,
                "Open-Meteo API"
        );

        return weatherDataRepository.save(weatherData);
    }

    /**
     * Chuyển đổi weather_code thành mô tả điều kiện thời tiết
     *
     * @param weatherCode Mã thời tiết từ Open-Meteo
     * @return Mô tả điều kiện thời tiết
     */
    private String getWeatherCondition(Integer weatherCode) {
        if (weatherCode == null) {
            return "Unknown";
        }

        // WMO Weather interpretation codes (WW)
        if (weatherCode >= 0 && weatherCode <= 1) {
            return "Clear sky";
        }
        if (weatherCode >= 2 && weatherCode <= 3) {
            return "Partly cloudy";
        }
        if (weatherCode >= 45 && weatherCode <= 48) {
            return "Foggy";
        }
        if (weatherCode >= 51 && weatherCode <= 55) {
            return "Drizzle";
        }
        if (weatherCode >= 56 && weatherCode <= 57) {
            return "Freezing Drizzle";
        }
        if (weatherCode >= 61 && weatherCode <= 65) {
            return "Rain";
        }
        if (weatherCode >= 66 && weatherCode <= 67) {
            return "Freezing Rain";
        }
        if (weatherCode >= 71 && weatherCode <= 77) {
            return "Snow";
        }
        if (weatherCode >= 80 && weatherCode <= 82) {
            return "Rain showers";
        }
        if (weatherCode >= 85 && weatherCode <= 86) {
            return "Snow showers";
        }
        if (weatherCode >= 95) {
            return "Thunderstorm";
        }

        return "Unknown";
    }

    /**
     * Kiểm tra xem có điều kiện cảnh báo không (độ ẩm > 50% và có mưa)
     *
     * @param weatherData Dữ liệu thời tiết
     * @return true nếu cần cảnh báo
     */
    public boolean shouldAlert(WeatherData weatherData) {
        if (weatherData == null) {
            return false;
        }

        boolean highHumidity = weatherData.getHumidity() != null && weatherData.getHumidity() > 50;
        boolean hasRain = weatherData.getWeatherCondition() != null
                && (weatherData.getWeatherCondition().toLowerCase().contains("rain")
                || weatherData.getWeatherCondition().toLowerCase().contains("drizzle")
                || weatherData.getWeatherCondition().toLowerCase().contains("shower"));

        return highHumidity && hasRain;
    }
}
