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
import org.springframework.security.access.AccessDeniedException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import com.hotelbooking.reservation.persistence.ReservationSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.ZoneOffset;

@Service
public class ReservationService {

    private static final Set<ReservationStatus> BLOCKING_STATUSES =
            Set.of(ReservationStatus.PENDING, ReservationStatus.CONFIRMED);

    private final RoomRepository rooms;
    private final ReservationRepository reservations;
    private final JdbcTemplate jdbcTemplate;

    public ReservationService(RoomRepository rooms, ReservationRepository reservations, JdbcTemplate jdbcTemplate) {
        this.rooms = rooms;
        this.reservations = reservations;
        this.jdbcTemplate = jdbcTemplate;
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

        return reservationId;
    }

    @Transactional(readOnly = true)
    public ReservationDetails findById(UUID reservationId, UUID requesterId, boolean staffOrAdmin) {
        return toDetails(requireAccessibleReservation(reservationId, requesterId, staffOrAdmin));
    }

    @Transactional(readOnly = true)
    public Page<ReservationDetails> list(
            UUID requesterId,
            boolean staffOrAdmin,
            ReservationStatus status,
            LocalDate from,
            LocalDate to,
            Pageable page
    ) {
        if (from != null && to != null && !to.isAfter(from)) {
            throw new IllegalArgumentException("'to' must be after 'from'");
        }

        UUID guestFilter = staffOrAdmin ? null : requesterId;
        return reservations.findAll(
                ReservationSpecifications.matching(guestFilter, status, from, to), page
        ).map(this::toDetails);
    }

    @Transactional
    public ReservationDetails cancel(UUID reservationId, UUID requesterId, boolean staffOrAdmin) {
        Reservation reservation = requireAccessibleReservation(reservationId, requesterId, staffOrAdmin);
        reservation.cancel(LocalDate.now(ZoneOffset.UTC));
        return toDetails(reservation);
    }

    private Reservation requireAccessibleReservation(
            UUID reservationId, UUID requesterId, boolean staffOrAdmin
    ) {
        Reservation reservation = reservations.findById(reservationId)
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));

        if (!staffOrAdmin && !reservation.getGuestId().equals(requesterId)) {
            throw new AccessDeniedException("You can only access your own reservations");
        }

        return reservation;
    }

    private ReservationDetails toDetails(Reservation reservation) {
        DateRange dates = reservation.getDates();
        return new ReservationDetails(
                reservation.getId(),
                reservation.getRoomId(),
                reservation.getGuestId(),
                dates.checkIn(),
                dates.checkOut(),
                reservation.getStatus(),
                reservation.getTotalPrice().amount()
        );
    }
}