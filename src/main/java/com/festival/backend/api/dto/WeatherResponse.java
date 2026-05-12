package com.festival.backend.api.dto;

public record WeatherResponse(String locationQuery, String description, double tempC, int humidityPercent) {
}
