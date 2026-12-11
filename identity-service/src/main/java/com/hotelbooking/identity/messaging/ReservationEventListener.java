package com.hotelbooking.identity.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotelbooking.common.event.ReservationEvent;
import com.hotelbooking.common.event.ReservationRequested;
import com.hotelbooking.identity.application.GuestVerificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.messaging", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ReservationEventListener {

    private static final Logger log = LoggerFactory.getLogger(ReservationEventListener.class);

    private final ObjectMapper objectMapper;
    private final GuestVerificationService verificationService;
    private final GuestEventPublisher publisher;

    public ReservationEventListener(ObjectMapper objectMapper,
                                    GuestVerificationService verificationService,
                                    GuestEventPublisher publisher) {
        this.objectMapper = objectMapper;
        this.verificationService = verificationService;
        this.publisher = publisher;
    }

    @KafkaListener(topics = "reservation-events")
    public void onReservationRequested(String payload) throws JsonProcessingException {
        ReservationRequested requested = objectMapper.readValue(payload, ReservationRequested.class);
        ReservationEvent result = verificationService.verify(requested);
        publisher.publish(result);
        log.info("Reservation {} checked for guest {}: {}",
                requested.reservationId(), requested.guestId(), result.getClass().getSimpleName());
    }
}