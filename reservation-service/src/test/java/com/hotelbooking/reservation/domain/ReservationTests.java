package com.hotelbooking.reservation.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReservationTests {
    private static final LocalDate CHECK_IN = LocalDate.of(2027, 1, 10);
    private static final LocalDate CHECK_OUT = CHECK_IN.plusDays(2);

    @Test
    void rejectsCheckOutOnOrBeforeCheckIn() {
        assertThatThrownBy(() -> new DateRange(CHECK_IN, CHECK_IN))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DateRange(CHECK_IN, CHECK_IN.minusDays(1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void detectsOverlapAndAllowsSameDayTurnover() {
        DateRange dates = new DateRange(CHECK_IN, CHECK_OUT);

        assertThat(dates.overlaps(new DateRange(CHECK_IN.plusDays(1), CHECK_OUT.plusDays(1))))
                .isTrue();
        assertThat(dates.overlaps(new DateRange(CHECK_OUT, CHECK_OUT.plusDays(1))))
                .isFalse();
    }

    @Test
    void createsPendingReservationWithPriceForAllNights() {
        Reservation reservation = newReservation();

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.PENDING);
        assertThat(reservation.getTotalPrice().amount()).isEqualByComparingTo("250.00");
    }

    @Test
    void allowsCancellationBeforeCheckInOnlyOnce() {
        Reservation reservation = newReservation();

        reservation.cancel(CHECK_IN.minusDays(1));

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CANCELLED);
        assertThatThrownBy(() -> reservation.cancel(CHECK_IN.minusDays(1)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsCancellationOnCheckInDate() {
        Reservation reservation = newReservation();

        assertThatThrownBy(() -> reservation.cancel(CHECK_IN))
                .isInstanceOf(IllegalStateException.class);
        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.PENDING);
    }

    private Reservation newReservation() {
        Room room = new Room("101", RoomType.SINGLE, 1, new Money(new BigDecimal("125.00")));
        return new Reservation(room, UUID.randomUUID(), new DateRange(CHECK_IN, CHECK_OUT));
    }
}