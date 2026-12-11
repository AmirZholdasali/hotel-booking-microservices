package com.hotelbooking.reservation.persistence;

import com.hotelbooking.reservation.domain.Reservation;
import com.hotelbooking.reservation.domain.ReservationStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class ReservationSpecifications {

    private ReservationSpecifications() {
    }

    public static Specification<Reservation> matching(
            UUID guestId, ReservationStatus status, LocalDate from, LocalDate to
    ) {
        return (reservation, query, cb) -> {
            List<Predicate> filters = new ArrayList<>();
            var dates = reservation.get("dates");

            if (guestId != null) {
                filters.add(cb.equal(reservation.get("guestId"), guestId));
            }
            if (status != null) {
                filters.add(cb.equal(reservation.get("status"), status));
            }
            if (from != null) {
                filters.add(cb.greaterThan(dates.<LocalDate>get("checkOut"), from));
            }
            if (to != null) {
                filters.add(cb.lessThan(dates.<LocalDate>get("checkIn"), to));
            }

            return cb.and(filters.toArray(Predicate[]::new));
        };
    }
}