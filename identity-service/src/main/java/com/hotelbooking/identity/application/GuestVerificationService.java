package com.hotelbooking.identity.application;

import com.hotelbooking.common.event.GuestRejected;
import com.hotelbooking.common.event.GuestVerified;
import com.hotelbooking.common.event.ReservationEvent;
import com.hotelbooking.common.event.ReservationRequested;
import com.hotelbooking.identity.persistence.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class GuestVerificationService {

    private final UserRepository userRepository;

    public GuestVerificationService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public ReservationEvent verify(ReservationRequested requested) {
        UUID reservationId = requested.reservationId();
        UUID guestId = requested.guestId();
        return userRepository.findById(guestId)
                .map(user -> user.canLogIn()
                        ? verified(reservationId, guestId)
                        : rejected(reservationId, guestId, "USER_BLOCKED"))
                .orElseGet(() -> rejected(reservationId, guestId, "USER_NOT_FOUND"));
    }

    private ReservationEvent verified(UUID reservationId, UUID guestId) {
        return new GuestVerified(UUID.randomUUID(), Instant.now(), reservationId, guestId);
    }

    private ReservationEvent rejected(UUID reservationId, UUID guestId, String reason) {
        return new GuestRejected(UUID.randomUUID(), Instant.now(), reservationId, guestId, reason);
    }
}