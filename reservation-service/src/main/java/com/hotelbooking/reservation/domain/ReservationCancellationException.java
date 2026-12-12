package com.hotelbooking.reservation.domain;

public class ReservationCancellationException extends IllegalStateException {

    public ReservationCancellationException(String message) {
        super(message);
    }
}