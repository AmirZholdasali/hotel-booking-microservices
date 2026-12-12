package com.hotelbooking.reservation.persistence;

import com.hotelbooking.reservation.domain.DateRange;
import com.hotelbooking.reservation.domain.Reservation;
import com.hotelbooking.reservation.domain.ReservationStatus;
import com.hotelbooking.reservation.domain.Room;
import com.hotelbooking.reservation.domain.RoomType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class RoomSpecifications {

    private RoomSpecifications() {
    }

    public static Specification<Room> matching(
            RoomType type, Integer capacity, BigDecimal maxPrice, DateRange dates
    ) {
        return (room, query, cb) -> {
            List<Predicate> filters = new ArrayList<>();

            if (type != null) {
                filters.add(cb.equal(room.get("type"), type));
            }
            if (capacity != null) {
                filters.add(cb.ge(room.<Integer>get("capacity"), capacity));
            }
            if (maxPrice != null) {
                filters.add(cb.lessThanOrEqualTo(
                        room.get("pricePerNight").<BigDecimal>get("amount"), maxPrice));
            }
            if (dates != null) {
                var overlaps = query.subquery(Integer.class);
                var booking = overlaps.from(Reservation.class);
                var bookingDates = booking.get("dates");

                overlaps.select(cb.literal(1)).where(
                        cb.equal(booking.get("room"), room),
                        booking.get("status").in(
                                ReservationStatus.PENDING, ReservationStatus.CONFIRMED),
                        cb.lessThan(bookingDates.<LocalDate>get("checkIn"), dates.checkOut()),
                        cb.greaterThan(bookingDates.<LocalDate>get("checkOut"), dates.checkIn())
                );

                filters.add(cb.isTrue(room.get("active")));
                filters.add(cb.not(cb.exists(overlaps)));
            }

            return cb.and(filters.toArray(Predicate[]::new));
        };
    }
}