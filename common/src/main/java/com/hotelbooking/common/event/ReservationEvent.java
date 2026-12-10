package com.hotelbooking.common.event;

import java.time.Instant;
import java.util.UUID;

public interface ReservationEvent {

    UUID eventId();

    Instant occurredAt();

    UUID reservationId();

    default String messageKey() {
        return reservationId().toString();
    }
}