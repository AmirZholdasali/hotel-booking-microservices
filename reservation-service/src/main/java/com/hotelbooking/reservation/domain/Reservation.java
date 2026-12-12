package com.hotelbooking.reservation.domain;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "reservations")
public class Reservation {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(name = "guest_id", nullable = false)
    private UUID guestId;

    @Embedded
    private DateRange dates;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReservationStatus status;

    @Embedded
    @AttributeOverride(name = "amount", column = @Column(
            name = "total_price", nullable = false, precision = 12, scale = 2))
    private Money totalPrice;

    @Version
    @Column(nullable = false)
    private long version;

    protected Reservation() {
    }

    public Reservation(Room room, UUID guestId, DateRange dates) {
        this.room = Objects.requireNonNull(room, "Room is required");
        this.guestId = Objects.requireNonNull(guestId, "Guest id is required");
        this.dates = Objects.requireNonNull(dates, "Reservation dates are required");

        if (!room.isActive()) {
            throw new RoomInactiveException();
        }

        this.status = ReservationStatus.PENDING;
        this.totalPrice = room.priceFor(dates);
    }

    public void cancel(LocalDate today) {
        Objects.requireNonNull(today, "Current date is required");

        if (status == ReservationStatus.CANCELLED) {
            throw new ReservationCancellationException("Reservation is already cancelled");
        }
        if (!today.isBefore(dates.checkIn())) {
            throw new ReservationCancellationException(
                    "Reservation can only be cancelled before check-in");
        }

        status = ReservationStatus.CANCELLED;
    }

    public UUID getId() {
        return id;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public Money getTotalPrice() {
        return totalPrice;
    }

    public UUID getGuestId() {
        return guestId;
    }

    public UUID getRoomId() {
        return room.getId();
    }

    public DateRange getDates() {
        return dates;
    }

    public void confirmGuestVerification() {
        if (status == ReservationStatus.PENDING) {
            status = ReservationStatus.CONFIRMED;
        }
    }

    public void rejectGuestVerification() {
        if (status == ReservationStatus.PENDING) {
            status = ReservationStatus.CANCELLED;
        }
    }
}