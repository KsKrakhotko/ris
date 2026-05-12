package com.festival.backend.domain.event;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class FestivalDomainEventPublisher {

    private final List<ApplicationApprovedListener> approvedListeners;

    public FestivalDomainEventPublisher(List<ApplicationApprovedListener> approvedListeners) {
        this.approvedListeners = approvedListeners;
    }

    public void publish(FestivalApplicationApprovedEvent event) {
        approvedListeners.forEach(listener -> listener.onEvent(event));
    }
}
