package com.hotelbooking.reservation.domain;

public class RoomInactiveException extends IllegalStateException {

    public RoomInactiveException() {
        super("Room is inactive");
    }
}