package com.festival.backend.application.strategy;

import com.festival.backend.domain.model.ApplicationStatus;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class ApplicationDecisionStrategyFactory {

    private final Map<ApplicationStatus, ApplicationDecisionStrategy> byTarget;

    public ApplicationDecisionStrategyFactory(List<ApplicationDecisionStrategy> strategies) {
        this.byTarget = strategies.stream()
                .collect(Collectors.toMap(
                        ApplicationDecisionStrategy::targetStatus,
                        Function.identity(),
                        (a, b) -> a,
                        () -> new EnumMap<>(ApplicationStatus.class)));
    }

    public ApplicationDecisionStrategy forDecision(ApplicationStatus decision) {
        ApplicationDecisionStrategy strategy = byTarget.get(decision);
        if (strategy == null) {
            throw new IllegalArgumentException("Неподдерживаемое решение по заявке: " + decision);
        }
        return strategy;
    }
}
