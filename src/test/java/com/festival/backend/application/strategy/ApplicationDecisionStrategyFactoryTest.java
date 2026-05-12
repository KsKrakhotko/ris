package com.festival.backend.application.strategy;

import com.festival.backend.domain.model.ApplicationStatus;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApplicationDecisionStrategyFactoryTest {

    @Test
    void returnsStrategyForApproveAndReject() {
        ApplicationDecisionStrategyFactory factory = new ApplicationDecisionStrategyFactory(
                List.of(new ApproveApplicationStrategy(), new RejectApplicationStrategy()));
        assertThat(factory.forDecision(ApplicationStatus.APPROVED)).isInstanceOf(ApproveApplicationStrategy.class);
        assertThat(factory.forDecision(ApplicationStatus.REJECTED)).isInstanceOf(RejectApplicationStrategy.class);
    }

    @Test
    void rejectsUnsupportedDecision() {
        ApplicationDecisionStrategyFactory factory = new ApplicationDecisionStrategyFactory(
                List.of(new ApproveApplicationStrategy(), new RejectApplicationStrategy()));
        assertThatThrownBy(() -> factory.forDecision(ApplicationStatus.PENDING))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
