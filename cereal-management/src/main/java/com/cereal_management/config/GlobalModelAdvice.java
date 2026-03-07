package com.cereal_management.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.cereal_management.dto.OpenMeteoResponse;
import com.cereal_management.service.WeatherService;

@ControllerAdvice
public class GlobalModelAdvice {
    private static final Logger logger = LoggerFactory.getLogger(GlobalModelAdvice.class);

    @Autowired
    private WeatherService weatherService;

    @ModelAttribute
    public void addWeather(Model model) {
        try {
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
        } catch (Exception ex) {
            logger.warn("Skip weather model enrichment due to weather API error: {}", ex.getMessage());
        }
    }
}
