package com.hotelbooking.common.event;

import java.time.Instant;
import java.util.UUID;

public record GuestRejected(
        UUID eventId,
        Instant occurredAt,
        UUID reservationId,
        UUID guestId,
        String reason
) implements ReservationEvent {
}