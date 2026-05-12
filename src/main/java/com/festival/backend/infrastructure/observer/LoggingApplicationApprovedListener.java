package com.festival.backend.infrastructure.observer;

import com.festival.backend.domain.event.ApplicationApprovedListener;
import com.festival.backend.domain.event.FestivalApplicationApprovedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LoggingApplicationApprovedListener implements ApplicationApprovedListener {

    private static final Logger log = LoggerFactory.getLogger(LoggingApplicationApprovedListener.class);

    @Override
    public void onEvent(FestivalApplicationApprovedEvent event) {
        log.info("Заявка {} на фестиваль {} одобрена для пользователя {}",
                event.applicationId(), event.festivalId(), event.participantUserId());
    }
}
