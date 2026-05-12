package com.festival.backend.domain.event;

@FunctionalInterface
public interface FestivalDomainEventListener<E extends FestivalDomainEvent> {

    void onEvent(E event);
}
