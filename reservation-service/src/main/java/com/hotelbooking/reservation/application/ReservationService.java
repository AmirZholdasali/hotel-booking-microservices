package com.hotelbooking.reservation.application;

import com.hotelbooking.reservation.domain.DateRange;
import com.hotelbooking.reservation.domain.Reservation;
import com.hotelbooking.reservation.domain.ReservationStatus;
import com.hotelbooking.reservation.domain.Room;
import com.hotelbooking.reservation.persistence.ReservationRepository;
import com.hotelbooking.reservation.persistence.RoomRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

@Service
public class ReservationService {

    private static final Set<ReservationStatus> BLOCKING_STATUSES =
            Set.of(ReservationStatus.PENDING, ReservationStatus.CONFIRMED);

    private final RoomRepository rooms;
    private final ReservationRepository reservations;

    public ReservationService(RoomRepository rooms, ReservationRepository reservations) {
        this.rooms = rooms;
        this.reservations = reservations;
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
        return reservations.save(reservation).getId();
    }
}