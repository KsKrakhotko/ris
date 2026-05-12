package com.festival.backend.application.strategy;

import com.festival.backend.domain.model.ApplicationStatus;

public interface ApplicationDecisionStrategy {

    ApplicationStatus targetStatus();

    void validateTransition(com.festival.backend.domain.model.ApplicationStatus current);
}
