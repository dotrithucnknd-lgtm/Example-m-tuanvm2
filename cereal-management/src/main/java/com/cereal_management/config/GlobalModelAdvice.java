package com.cereal_management.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.cereal_management.dto.OpenMeteoResponse;
import com.cereal_management.service.WeatherService;

@ControllerAdvice
public class GlobalModelAdvice {

    @Autowired
    private WeatherService weatherService;

    @ModelAttribute
    public void addWeather(Model model) {
        OpenMeteoResponse response = weatherService.getCurrentWeather();

        if (response != null && response.getCurrent() != null) {
            model.addAttribute("weather", response.getCurrent());
            model.addAttribute(
                "weatherIcon",
                weatherService.getWeatherIconKey(
                    response.getCurrent().getWeather_code()
                )
            );
            model.addAttribute("weatherCondition", weatherService.getWeatherCondition(response.getCurrent().getWeather_code()));
        }
    }
}