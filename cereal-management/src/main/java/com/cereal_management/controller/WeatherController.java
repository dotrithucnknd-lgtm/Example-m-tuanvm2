package com.cereal_management.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cereal_management.service.WeatherService;

@RestController
public class WeatherController {

    private final WeatherService weatherService;

    public WeatherController(WeatherService weatherService) {
        this.weatherService = weatherService;
    }

    @GetMapping("/weather")
    public double getWeather() {
        return weatherService
                .getCurrentWeather()
                .getCurrent()
                .getTemperature_2m();
    }
}
