package com.hotelbooking.reservation.application;

import java.util.UUID;

public class RoomNotFoundException extends RuntimeException {

    public RoomNotFoundException(UUID roomId) {
        super("Room not found: " + roomId);
    }
}