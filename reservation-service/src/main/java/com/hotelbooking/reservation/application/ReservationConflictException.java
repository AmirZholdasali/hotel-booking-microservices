package com.hotelbooking.reservation.application;

import java.util.UUID;

public class ReservationConflictException extends RuntimeException {

    public ReservationConflictException(UUID roomId) {
        super("Room already has a reservation for the requested dates: " + roomId);
    }
}