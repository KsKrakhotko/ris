package com.festival.backend.application.strategy;

import com.festival.backend.domain.exception.ForbiddenOperationException;
import com.festival.backend.domain.model.ApplicationStatus;
import org.springframework.stereotype.Component;

@Component
public class ApproveApplicationStrategy implements ApplicationDecisionStrategy {

    @Override
    public ApplicationStatus targetStatus() {
        return ApplicationStatus.APPROVED;
    }

    @Override
    public void validateTransition(ApplicationStatus current) {
        if (current != ApplicationStatus.PENDING) {
            throw new ForbiddenOperationException("Можно подтвердить только заявку в статусе PENDING");
        }
    }
}
