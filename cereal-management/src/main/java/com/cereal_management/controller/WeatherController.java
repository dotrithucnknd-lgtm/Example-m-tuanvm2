package com.cereal_management.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.cereal_management.dto.OpenMeteoResponse;
import com.cereal_management.model.WeatherData;
import com.cereal_management.service.WeatherService;

@Controller
public class WeatherController {

    @Autowired
    private WeatherService weatherService;

    @GetMapping("/weather")
    public String weatherPage(Model model) {
        model.addAttribute("title", "Weather Conditions");
        return "weather";
    }

    @GetMapping({"/api/weather/current", "/weather/current"})
    @ResponseBody
    public OpenMeteoResponse getWeather(
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude
    ) {
        if (latitude != null && longitude != null) {
            return weatherService.getCurrentWeather(latitude, longitude);
        }
        return weatherService.getCurrentWeather();
    }

    @GetMapping({"/api/weather/temperature", "/weather/temperature"})
    @ResponseBody
    public double getTemperature() {
        OpenMeteoResponse response = weatherService.getCurrentWeather();
        if (response != null && response.getCurrent() != null) {
            Double temp = response.getCurrent().getTemperature_2m();
            return temp != null ? temp : 0.0;
        }
        return 0.0;
    }

    @GetMapping({"/api/weather/fetch", "/weather/fetch"})
    @ResponseBody
    public WeatherData fetchAndSaveWeather(
            @RequestParam(required = false, defaultValue = "1") Long climateZoneId,
            @RequestParam(required = false, defaultValue = "21.03") Double latitude,
            @RequestParam(required = false, defaultValue = "105.85") Double longitude
    ) {
        return weatherService.fetchAndSaveWeatherData(climateZoneId, latitude, longitude);
    }
}
