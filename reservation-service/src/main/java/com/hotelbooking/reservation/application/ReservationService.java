package com.hotelbooking.reservation.application;

import com.hotelbooking.reservation.domain.DateRange;
import com.hotelbooking.reservation.domain.Reservation;
import com.hotelbooking.reservation.domain.ReservationStatus;
import com.hotelbooking.reservation.domain.Room;
import com.hotelbooking.reservation.persistence.ReservationRepository;
import com.hotelbooking.reservation.persistence.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.context.ApplicationEventPublisher;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Service
public class ReservationService {

    private static final Set<ReservationStatus> BLOCKING_STATUSES =
            Set.of(ReservationStatus.PENDING, ReservationStatus.CONFIRMED);

    private final RoomRepository rooms;
    private final ReservationRepository reservations;
    private final JdbcTemplate jdbcTemplate;
    private final ApplicationEventPublisher events;

    public ReservationService(RoomRepository rooms, ReservationRepository reservations, JdbcTemplate jdbcTemplate, ApplicationEventPublisher events) {
        this.rooms = rooms;
        this.reservations = reservations;
        this.jdbcTemplate = jdbcTemplate;
        this.events = events;
    }

    @Transactional
    public UUID create(UUID roomId, UUID guestId, DateRange dates) {
        Room room = rooms.findForBooking(roomId)
                .orElseThrow(() -> new RoomNotFoundException(roomId));

        if (reservations.existsOverlapping(
                roomId, BLOCKING_STATUSES, dates.checkIn(), dates.checkOut())) {
            throw new ReservationConflictException(roomId);
        }

        Reservation reservation = new Reservation(room, guestId, dates);
        UUID reservationId = reservations.saveAndFlush(reservation).getId();

        jdbcTemplate.update("""
                INSERT INTO reservation_outbox (event_id, reservation_id, guest_id, occurred_at)
                VALUES (?, ?, ?, ?)
                """, UUID.randomUUID(), reservationId, guestId, Timestamp.from(Instant.now()));
        events.publishEvent(new ReservationCreated(reservationId));
        return reservationId;
    }
}