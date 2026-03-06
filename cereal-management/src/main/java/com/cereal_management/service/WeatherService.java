package com.cereal_management.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import com.cereal_management.dto.OpenMeteoResponse;
import com.cereal_management.model.WeatherData;
import com.cereal_management.repository.ClimateZoneRepository;
import com.cereal_management.repository.WeatherDataRepository;

@Service
public class WeatherService {
    private static final double HUMIDITY_ALERT_THRESHOLD = 70.0;
    private static final int WEATHER_API_CONNECT_TIMEOUT_MS = 2000;
    private static final int WEATHER_API_READ_TIMEOUT_MS = 3000;

    private final RestTemplate restTemplate = createRestTemplate();

    @Autowired
    private WeatherDataRepository weatherDataRepository;

    @Autowired
    private ClimateZoneRepository climateZoneRepository;

    // ====== đọc từ application.yml ======
    @Value("${weather.api.url}")
    private String apiUrl;

    @Value("${weather.api.latitude}")
    private double defaultLatitude;

    @Value("${weather.api.longitude}")
    private double defaultLongitude;

    /**
     * Lấy dữ liệu thời tiết theo tọa độ
     */
    public OpenMeteoResponse getCurrentWeather(double latitude, double longitude) {
        String url = String.format(
                apiUrl
                + "?latitude=%.4f&longitude=%.4f"
                + "&current=temperature_2m,relative_humidity_2m,rain,weather_code"
                + "&timezone=Asia/Ho_Chi_Minh",
                latitude, longitude
        );

        return restTemplate.getForObject(url, OpenMeteoResponse.class);
    }

    private RestTemplate createRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(WEATHER_API_CONNECT_TIMEOUT_MS);
        factory.setReadTimeout(WEATHER_API_READ_TIMEOUT_MS);
        return new RestTemplate(factory);
    }

    /**
     * Lấy theo config mặc định trong yml
     */
    @Cacheable("weather")
    public OpenMeteoResponse getCurrentWeather() {
        return getCurrentWeather(defaultLatitude, defaultLongitude);
    }

    /**
     * Lưu DB
     */
    public WeatherData fetchAndSaveWeatherData(Long climateZoneId, double latitude, double longitude) {
        OpenMeteoResponse response = getCurrentWeather(latitude, longitude);

        if (response == null || response.getCurrent() == null) {
            throw new RuntimeException("Không thể lấy dữ liệu thời tiết từ API");
        }

        OpenMeteoResponse.Current current = response.getCurrent();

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

    public String getWeatherCondition(Integer weatherCode) {
        if (weatherCode == null) return "Unknown";

        if (weatherCode <= 1) return "Clear sky";
        if (weatherCode <= 3) return "Partly cloudy";
        if (weatherCode <= 48) return "Foggy";
        if (weatherCode <= 55) return "Drizzle";
        if (weatherCode <= 57) return "Freezing Drizzle";
        if (weatherCode <= 65) return "Rain";
        if (weatherCode <= 67) return "Freezing Rain";
        if (weatherCode <= 77) return "Snow";
        if (weatherCode <= 82) return "Rain showers";
        if (weatherCode <= 86) return "Snow showers";
        if (weatherCode >= 95) return "Thunderstorm";

        return "Unknown";
    }

    public String getWeatherIconKey(Integer weatherCode) {
        if (weatherCode == null) return "unknown";
        if (weatherCode <= 1) return "clear";
        if (weatherCode <= 3) return "partly";
        if (weatherCode <= 48) return "fog";
        if (weatherCode <= 55) return "drizzle";
        if (weatherCode <= 57) return "freeze-drizzle";
        if (weatherCode <= 65) return "rain";
        if (weatherCode <= 67) return "freeze-rain";
        if (weatherCode <= 77) return "snow";
        if (weatherCode >= 95) return "thunder";

        return "unknown";
    }

    /**
     * Kiểm tra có cần cảnh báo không
     */
    public boolean shouldAlert(WeatherData weatherData) {
        if (weatherData == null) return false;

        boolean highHumidity = weatherData.getHumidity() != null
                && weatherData.getHumidity() >= HUMIDITY_ALERT_THRESHOLD;

        boolean hasRain = weatherData.getWeatherCondition() != null
                && (weatherData.getWeatherCondition().toLowerCase().contains("rain")
                || weatherData.getWeatherCondition().toLowerCase().contains("drizzle")
                || weatherData.getWeatherCondition().toLowerCase().contains("shower"));

        return hasRain || highHumidity;
    }
}
