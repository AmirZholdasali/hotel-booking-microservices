package com.hotelbooking.identity.messaging;

import com.hotelbooking.common.event.ReservationEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.messaging", name = "enabled", havingValue = "false")
public class LoggingGuestEventPublisher implements GuestEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(LoggingGuestEventPublisher.class);

    @Override
    public void publish(ReservationEvent event) {
        log.info("Messaging is disabled, event not sent: {}", event);
    }
}