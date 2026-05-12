package com.festival.backend.application.service;

import com.festival.backend.api.dto.WeatherResponse;
import com.festival.backend.domain.exception.NotFoundException;
import com.festival.backend.infrastructure.persistence.repository.FestivalRepository;
import com.festival.backend.infrastructure.weather.OpenWeatherClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WeatherApplicationService {

    private final FestivalRepository festivalRepository;
    private final OpenWeatherClient openWeatherClient;

    public WeatherApplicationService(FestivalRepository festivalRepository, OpenWeatherClient openWeatherClient) {
        this.festivalRepository = festivalRepository;
        this.openWeatherClient = openWeatherClient;
    }

    @Transactional(readOnly = true)
    public WeatherResponse forFestival(long festivalId) {
        var festival = festivalRepository.findById(festivalId)
                .orElseThrow(() -> new NotFoundException("Фестиваль не найден"));
        return openWeatherClient.currentByCityQuery(festival.getLocation());
    }
}
