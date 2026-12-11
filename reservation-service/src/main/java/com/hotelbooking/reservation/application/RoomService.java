package com.hotelbooking.reservation.application;

import com.hotelbooking.reservation.domain.DateRange;
import com.hotelbooking.reservation.domain.Money;
import com.hotelbooking.reservation.domain.Room;
import com.hotelbooking.reservation.domain.RoomType;
import com.hotelbooking.reservation.persistence.RoomRepository;
import com.hotelbooking.reservation.persistence.RoomSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class RoomService {

    private final RoomRepository rooms;

    public RoomService(RoomRepository rooms) {
        this.rooms = rooms;
    }

    public RoomDetails findById(UUID id) {
        return toDetails(requireRoom(id));
    }

    public Page<RoomDetails> search(
            RoomType type, Integer capacity, BigDecimal maxPrice, DateRange dates, Pageable page
    ) {
        return rooms.findAll(RoomSpecifications.matching(type, capacity, maxPrice, dates), page)
                .map(this::toDetails);
    }

    @Transactional
    public RoomDetails create(
            String number, RoomType type, int capacity, Money price, boolean active
    ) {
        return toDetails(rooms.save(new Room(number, type, capacity, price, active)));
    }

    @Transactional
    public RoomDetails update(
            UUID id, String number, RoomType type, int capacity, Money price, boolean active
    ) {
        Room room = requireRoom(id);
        room.update(number, type, capacity, price, active);
        return toDetails(room);
    }

    private Room requireRoom(UUID id) {
        return rooms.findById(id).orElseThrow(() -> new RoomNotFoundException(id));
    }

    private RoomDetails toDetails(Room room) {
        return new RoomDetails(
                room.getId(), room.getNumber(), room.getType(), room.getCapacity(),
                room.getPricePerNight().amount(), room.isActive()
        );
    }
}