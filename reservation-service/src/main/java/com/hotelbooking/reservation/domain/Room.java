package com.hotelbooking.reservation.domain;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "rooms")
public class Room {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 20)
    private String number;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoomType type;

    @Column(nullable = false)
    private int capacity;

    @Embedded
    @AttributeOverride(name = "amount", column = @Column(
            name = "price_per_night", nullable = false, precision = 12, scale = 2))
    private Money pricePerNight;

    @Column(nullable = false)
    private boolean active;

    @Version
    @Column(nullable = false)
    private long version;

    @OneToMany(mappedBy = "room")
    private List<Reservation> reservations = new ArrayList<>();

    protected Room() {
    }

    public Room(String number, RoomType type, int capacity, Money pricePerNight) {
        String normalizedNumber = Objects.requireNonNull(number, "Room number is required").strip();
        if (normalizedNumber.isEmpty() || normalizedNumber.length() > 20) {
            throw new IllegalArgumentException("Room number must contain 1 to 20 characters");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Room capacity must be positive");
        }

        this.number = normalizedNumber;
        this.type = Objects.requireNonNull(type, "Room type is required");
        this.capacity = capacity;
        this.pricePerNight = Objects.requireNonNull(pricePerNight, "Nightly price is required");
        this.active = true;
    }

    public Money priceFor(DateRange dates) {
        return pricePerNight.multiply(dates.nights());
    }

    public UUID getId() {
        return id;
    }

    public boolean isActive() {
        return active;
    }
}