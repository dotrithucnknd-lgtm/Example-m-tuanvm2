package com.cereal_management.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.cereal_management.dto.OpenMeteoResponse;

@Service
public class WeatherService {

    @Value("${weather.api.url}")
    private String apiUrl;

    @Value("${weather.api.latitude}")
    private double latitude;

    @Value("${weather.api.longitude}")
    private double longitude;

    private final RestTemplate restTemplate = new RestTemplate();

    public OpenMeteoResponse getCurrentWeather() {

        String url = apiUrl
                + "?latitude=" + latitude
                + "&longitude=" + longitude
                + "&current=temperature_2m,relative_humidity_2m";

        return restTemplate.getForObject(url, OpenMeteoResponse.class);
    }
}
