package com.hotelbooking.reservation.web.dto;

import com.hotelbooking.reservation.domain.ReservationStatus;

import java.util.UUID;

public record CreateReservationResponse(UUID id, ReservationStatus status) {
}