package com.hotelbooking.reservation.web;

import com.hotelbooking.reservation.application.RoomDetails;
import com.hotelbooking.reservation.application.RoomService;
import com.hotelbooking.reservation.domain.DateRange;
import com.hotelbooking.reservation.domain.Money;
import com.hotelbooking.reservation.domain.RoomType;
import com.hotelbooking.reservation.web.dto.SaveRoomRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/rooms")
public class RoomController {

    private final RoomService rooms;

    public RoomController(RoomService rooms) {
        this.rooms = rooms;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public PagedModel<RoomDetails> search(
            @RequestParam(required = false) RoomType type,
            @RequestParam(required = false) @Positive Integer capacity,
            @RequestParam(required = false) @PositiveOrZero BigDecimal maxPrice,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate checkIn,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate checkOut,
            @PageableDefault(size = 20, sort = "number") Pageable page
    ) {
        if ((checkIn == null) != (checkOut == null)) {
            throw new IllegalArgumentException("Specify both checkIn and checkOut");
        }

        DateRange dates = checkIn == null ? null : new DateRange(checkIn, checkOut);
        return new PagedModel<>(rooms.search(type, capacity, maxPrice, dates, page));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public RoomDetails findById(@PathVariable UUID id) {
        return rooms.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
    public ResponseEntity<RoomDetails> create(@Valid @RequestBody SaveRoomRequest request) {
        RoomDetails room = rooms.create(
                request.number(), request.type(), request.capacity(),
                new Money(request.pricePerNight()), request.active()
        );
        return ResponseEntity.created(URI.create("/api/v1/rooms/" + room.id())).body(room);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
    public RoomDetails update(@PathVariable UUID id, @Valid @RequestBody SaveRoomRequest request) {
        return rooms.update(
                id, request.number(), request.type(), request.capacity(),
                new Money(request.pricePerNight()), request.active()
        );
    }
}