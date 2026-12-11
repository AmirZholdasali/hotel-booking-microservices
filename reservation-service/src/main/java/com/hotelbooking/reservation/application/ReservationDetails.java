package com.hotelbooking.reservation.application;

import com.hotelbooking.reservation.domain.ReservationStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ReservationDetails(
        UUID id,
        UUID roomId,
        UUID guestId,
        LocalDate checkIn,
        LocalDate checkOut,
        ReservationStatus status,
        BigDecimal totalPrice,
        String guestEmail
) {
    public ReservationDetails(
            UUID id, UUID roomId, UUID guestId,
            LocalDate checkIn, LocalDate checkOut,
            ReservationStatus status, BigDecimal totalPrice
    ) {
        this(id, roomId, guestId, checkIn, checkOut, status, totalPrice, null);
    }

    public ReservationDetails withGuestEmail(String email) {
        return new ReservationDetails(
                id, roomId, guestId, checkIn, checkOut, status, totalPrice, email
        );
    }
}