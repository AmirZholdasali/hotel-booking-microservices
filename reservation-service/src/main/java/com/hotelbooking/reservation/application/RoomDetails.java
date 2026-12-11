package com.hotelbooking.reservation.application;

import com.hotelbooking.reservation.domain.RoomType;

import java.math.BigDecimal;
import java.util.UUID;

public record RoomDetails(
        UUID id,
        String number,
        RoomType type,
        int capacity,
        BigDecimal pricePerNight,
        boolean active
) {
}