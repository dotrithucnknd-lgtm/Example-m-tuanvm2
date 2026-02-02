package com.cereal_management.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cereal_management.service.WeatherService;

@RestController
public class WeatherController {

    @Autowired
    private WeatherService weatherService;

    @GetMapping("/weather")
    public String weather() {

        var data = weatherService.getCurrentWeather();

        return "Temperature: " + data.getCurrent().getTemperature_2m()
                + " °C | Humidity: "
                + data.getCurrent().getRelative_humidity_2m() + "%";
    }
}
