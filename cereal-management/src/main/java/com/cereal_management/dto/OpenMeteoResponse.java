package com.cereal_management.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class OpenMeteoResponse {

    @JsonProperty("current")
    private Current current;

    @JsonProperty("current_units")
    private CurrentUnits currentUnits;

    public Current getCurrent() {
        return current;
    }

    public void setCurrent(Current current) {
        this.current = current;
    }

    public CurrentUnits getCurrentUnits() {
        return currentUnits;
    }

    public void setCurrentUnits(CurrentUnits currentUnits) {
        this.currentUnits = currentUnits;
    }

    public static class Current {
        @JsonProperty("temperature_2m")
        private Double temperature_2m;

        @JsonProperty("relative_humidity_2m")
        private Double relative_humidity_2m;

        @JsonProperty("rain")
        private Double rain;

        @JsonProperty("weather_code")
        private Integer weather_code;

        public Double getTemperature_2m() {
            return temperature_2m;
        }

        public void setTemperature_2m(Double temperature_2m) {
            this.temperature_2m = temperature_2m;
        }

        public Double getRelative_humidity_2m() {
            return relative_humidity_2m;
        }

        public void setRelative_humidity_2m(Double relative_humidity_2m) {
            this.relative_humidity_2m = relative_humidity_2m;
        }

        public Double getRain() {
            return rain;
        }

        public void setRain(Double rain) {
            this.rain = rain;
        }

        public Integer getWeather_code() {
            return weather_code;
        }

        public void setWeather_code(Integer weather_code) {
            this.weather_code = weather_code;
        }
    }

    public static class CurrentUnits {
        @JsonProperty("temperature_2m")
        private String temperature_2m;

        @JsonProperty("relative_humidity_2m")
        private String relative_humidity_2m;

        @JsonProperty("rain")
        private String rain;

        public String getTemperature_2m() {
            return temperature_2m;
        }

        public void setTemperature_2m(String temperature_2m) {
            this.temperature_2m = temperature_2m;
        }

        public String getRelative_humidity_2m() {
            return relative_humidity_2m;
        }

        public void setRelative_humidity_2m(String relative_humidity_2m) {
            this.relative_humidity_2m = relative_humidity_2m;
        }

        public String getRain() {
            return rain;
        }

        public void setRain(String rain) {
            this.rain = rain;
        }
    }
}
