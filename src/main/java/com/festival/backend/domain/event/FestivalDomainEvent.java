package com.festival.backend.domain.event;

import java.time.Instant;

public interface FestivalDomainEvent {

    Instant occurredAt();
}
