package com.festival.backend.domain.event;

import java.time.Instant;

public record FestivalApplicationApprovedEvent(long applicationId, long festivalId, long participantUserId,
                                              Instant occurredAt) implements FestivalDomainEvent {
}
