package com.hotelbooking.reservation.web;

import com.hotelbooking.reservation.application.ReservationService;
import com.hotelbooking.reservation.domain.DateRange;
import com.hotelbooking.reservation.domain.ReservationStatus;
import com.hotelbooking.reservation.web.dto.CreateReservationRequest;
import com.hotelbooking.reservation.web.dto.CreateReservationResponse;
import com.hotelbooking.reservation.application.ReservationDetails;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.RequestParam;
import com.hotelbooking.reservation.integration.IdentityGuestClient;
import org.springframework.data.domain.Page;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.time.LocalDate;
import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reservations")
public class ReservationController {

    private final ReservationService reservations;
    private final IdentityGuestClient identityGuestClient;

    public ReservationController(
            ReservationService reservations, IdentityGuestClient identityGuestClient
    ) {
        this.reservations = reservations;
        this.identityGuestClient = identityGuestClient;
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

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('GUEST', 'STAFF', 'ADMIN')")
    public ReservationDetails getById(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication
    ) {
        UUID requesterId = guestIdFrom(jwt);
        boolean staffOrAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_STAFF".equals(authority.getAuthority())
                        || "ROLE_ADMIN".equals(authority.getAuthority()));

        return reservations.findById(id, requesterId, staffOrAdmin);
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

    @GetMapping
    @PreAuthorize("hasAnyRole('GUEST', 'STAFF', 'ADMIN')")
    public PagedModel<ReservationDetails> list(
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication,
            @RequestParam(required = false) ReservationStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate to,
            @PageableDefault(size = 20, sort = {"dates.checkIn", "id"}) Pageable page
    ) {
        boolean staffOrAdmin = isStaffOrAdmin(authentication);
        Page<ReservationDetails> result = reservations.list(
                guestIdFrom(jwt), staffOrAdmin, status, from, to, page
        );

        if (!staffOrAdmin) {
            return new PagedModel<>(result);
        }

        Map<UUID, Optional<String>> emails = new HashMap<>();
        return new PagedModel<>(result.map(reservation ->
                emails.computeIfAbsent(
                        reservation.guestId(),
                        guestId -> identityGuestClient.findEmail(guestId, jwt.getTokenValue())
                ).map(reservation::withGuestEmail).orElse(reservation)
        ));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('GUEST', 'STAFF', 'ADMIN')")
    public ReservationDetails cancel(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication
    ) {
        return reservations.cancel(id, guestIdFrom(jwt), isStaffOrAdmin(authentication));
    }

    private boolean isStaffOrAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_STAFF".equals(authority.getAuthority())
                        || "ROLE_ADMIN".equals(authority.getAuthority()));
    }
}