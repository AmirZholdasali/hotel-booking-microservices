package com.hotelbooking.reservation.web.dto;

import com.hotelbooking.reservation.domain.RoomType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record SaveRoomRequest(
        @NotBlank @Size(max = 20) String number,
        @NotNull RoomType type,
        @NotNull @Positive Integer capacity,
        @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal pricePerNight,
        @NotNull Boolean active
) {
}