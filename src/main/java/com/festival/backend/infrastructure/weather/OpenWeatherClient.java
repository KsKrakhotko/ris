package com.festival.backend.infrastructure.weather;

import com.festival.backend.api.dto.WeatherResponse;
import com.festival.backend.domain.exception.DomainException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.nio.charset.StandardCharsets;

@Component
public class OpenWeatherClient {

    private final RestTemplate restTemplate;
    private final String apiKey;
    private final String baseUrl;

    public OpenWeatherClient(
            RestTemplate restTemplate,
            @Value("${app.open-weather.api-key}") String apiKey,
            @Value("${app.open-weather.base-url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
    }

    public WeatherResponse currentByCityQuery(String locationQuery) {
        if (apiKey == null || apiKey.isBlank() || "changeme".equals(apiKey) || "test".equals(apiKey)) {
            return new WeatherResponse(locationQuery, "API ключ не настроен", 0, 0);
        }
        URI uri = UriComponentsBuilder.fromUriString(baseUrl + "/weather")
                .queryParam("q", locationQuery)
                .queryParam("appid", apiKey)
                .queryParam("units", "metric")
                .queryParam("lang", "ru")
                .encode(StandardCharsets.UTF_8)
                .build()
                .toUri();
        try {
            JsonNode root = restTemplate.getForObject(uri, JsonNode.class);
            if (root == null || root.path("main").isMissingNode()) {
                throw new DomainException("Пустой ответ погодного API");
            }
            String description = root.path("weather").isArray() && root.path("weather").size() > 0
                    ? root.path("weather").get(0).path("description").asText("")
                    : "";
            double temp = root.path("main").path("temp").asDouble();
            int humidity = root.path("main").path("humidity").asInt();
            return new WeatherResponse(locationQuery, description, temp, humidity);
        } catch (RestClientException e) {
            throw new DomainException("Не удалось получить погоду: " + e.getMessage());
        }
    }
}
