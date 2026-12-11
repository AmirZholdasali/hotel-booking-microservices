package com.hotelbooking.reservation.web;

import com.hotelbooking.reservation.application.ReservationService;
import com.hotelbooking.reservation.domain.DateRange;
import com.hotelbooking.reservation.domain.ReservationStatus;
import com.hotelbooking.reservation.web.dto.CreateReservationRequest;
import com.hotelbooking.reservation.web.dto.CreateReservationResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reservations")
public class ReservationController {

    private final ReservationService reservations;

    public ReservationController(ReservationService reservations) {
        this.reservations = reservations;
    }

    @PostMapping
    @PreAuthorize("hasRole('GUEST')")
    public ResponseEntity<CreateReservationResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateReservationRequest request
    ) {
        UUID guestId = guestIdFrom(jwt);
        DateRange dates = new DateRange(request.checkIn(), request.checkOut());
        UUID id = reservations.create(request.roomId(), guestId, dates);

        return ResponseEntity.created(URI.create("/api/v1/reservations/" + id))
                .body(new CreateReservationResponse(id, ReservationStatus.PENDING));
    }

    private UUID guestIdFrom(Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing guest identity");
        }

        try {
            return UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid guest identity");
        }
    }
}