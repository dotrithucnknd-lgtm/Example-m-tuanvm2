package com.cereal_management.service;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.cereal_management.dto.OpenMeteoResponse;

@Service
public class WeatherService {

    private final RestTemplate restTemplate = new RestTemplate();

    public OpenMeteoResponse getCurrentWeather() {
        String url
                = "https://api.open-meteo.com/v1/forecast"
                + "?latitude=21.03&longitude=105.85&current=temperature_2m";

        return restTemplate.getForObject(url, OpenMeteoResponse.class);
    }
}
