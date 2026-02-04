package com.cereal_management.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "WEATHER_DATA")
public class WeatherData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "weather_id")
    private Long weatherId;

    @Column(name = "climate_zone_id")
    private Long climateZoneId;

    @Column(name = "temperature", columnDefinition = "DECIMAL(5,2)")
    private Double temperature;

    @Column(name = "humidity", columnDefinition = "DECIMAL(5,2)")
    private Double humidity;

    @Column(name = "weather_condition", length = 50)
    private String weatherCondition;

    @Column(name = "data_source", length = 50)
    private String dataSource;

    @Column(name = "recorded_at")
    private LocalDateTime recordedAt;

    protected WeatherData() {
    }

    public WeatherData(Long climateZoneId, Double temperature, Double humidity, 
                       String weatherCondition, String dataSource) {
        this.climateZoneId = climateZoneId;
        this.temperature = temperature;
        this.humidity = humidity;
        this.weatherCondition = weatherCondition;
        this.dataSource = dataSource;
        this.recordedAt = LocalDateTime.now();
    }

    // Getters and Setters
    public Long getWeatherId() {
        return weatherId;
    }

    public void setWeatherId(Long weatherId) {
        this.weatherId = weatherId;
    }

    public Long getClimateZoneId() {
        return climateZoneId;
    }

    public void setClimateZoneId(Long climateZoneId) {
        this.climateZoneId = climateZoneId;
    }

    public Double getTemperature() {
        return temperature;
    }

    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }

    public Double getHumidity() {
        return humidity;
    }

    public void setHumidity(Double humidity) {
        this.humidity = humidity;
    }

    public String getWeatherCondition() {
        return weatherCondition;
    }

    public void setWeatherCondition(String weatherCondition) {
        this.weatherCondition = weatherCondition;
    }

    public String getDataSource() {
        return dataSource;
    }

    public void setDataSource(String dataSource) {
        this.dataSource = dataSource;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(LocalDateTime recordedAt) {
        this.recordedAt = recordedAt;
    }
}
