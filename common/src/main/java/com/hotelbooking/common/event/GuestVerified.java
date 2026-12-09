package com.hotelbooking.common.event;

import java.time.Instant;
import java.util.UUID;

public record GuestVerified(
        UUID eventId,
        Instant occurredAt,
        UUID reservationId,
        UUID guestId
) implements ReservationEvent {
}