package com.cereal_management.dto;

public class OpenMeteoResponse {

    private Current current;

    public Current getCurrent() {
        return current;
    }

    public void setCurrent(Current current) {
        this.current = current;
    }

    public static class Current {

        private double temperature_2m;
        private int relative_humidity_2m;

        public double getTemperature_2m() {
            return temperature_2m;
        }

        public void setTemperature_2m(double temperature_2m) {
            this.temperature_2m = temperature_2m;
        }

        public int getRelative_humidity_2m() {
            return relative_humidity_2m;
        }

        public void setRelative_humidity_2m(int relative_humidity_2m) {
            this.relative_humidity_2m = relative_humidity_2m;
        }
    }
}
