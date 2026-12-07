package com.hotelbooking.reservation.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

@Embeddable
public record DateRange(
        @Column(name = "check_in", nullable = false) LocalDate checkIn,
        @Column(name = "check_out", nullable = false) LocalDate checkOut
) {
    public DateRange {
        Objects.requireNonNull(checkIn, "Check-in is required");
        Objects.requireNonNull(checkOut, "Check-out is required");

        if (!checkOut.isAfter(checkIn)) {
            throw new IllegalArgumentException("Check-out must be after check-in");
        }
    }

    public long nights() {
        return ChronoUnit.DAYS.between(checkIn, checkOut);
    }

    public boolean overlaps(DateRange other) {
        return checkIn.isBefore(other.checkOut)
                && other.checkIn.isBefore(checkOut);
    }
}