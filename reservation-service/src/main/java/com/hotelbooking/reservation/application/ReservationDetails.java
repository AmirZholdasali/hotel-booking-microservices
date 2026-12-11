package com.hotelbooking.reservation.application;

import com.hotelbooking.reservation.domain.ReservationStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ReservationDetails(
        UUID id,
        UUID roomId,
        UUID guestId,
        LocalDate checkIn,
        LocalDate checkOut,
        ReservationStatus status,
        BigDecimal totalPrice
) {
}