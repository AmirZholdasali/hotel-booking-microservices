package com.hotelbooking.identity.application;

import com.hotelbooking.common.event.GuestRejected;
import com.hotelbooking.common.event.GuestVerified;
import com.hotelbooking.common.event.ReservationEvent;
import com.hotelbooking.common.event.ReservationRequested;
import com.hotelbooking.identity.domain.Role;
import com.hotelbooking.identity.domain.User;
import com.hotelbooking.identity.persistence.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GuestVerificationServiceTests {

    @Mock UserRepository userRepository;
    @Mock Role role;
    @InjectMocks GuestVerificationService service;

    private ReservationRequested requestFor(UUID guestId) {
        return new ReservationRequested(UUID.randomUUID(), Instant.now(), UUID.randomUUID(), guestId);
    }

    @Test
    void activeGuestIsVerified() {
        User user = User.register("a@test.com", "hash", role);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        ReservationEvent result = service.verify(requestFor(user.getId()));

        assertThat(result).isInstanceOf(GuestVerified.class);
    }

    @Test
    void blockedGuestIsRejected() {
        User user = User.register("a@test.com", "hash", role);
        user.block(UUID.randomUUID());
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        ReservationEvent result = service.verify(requestFor(user.getId()));

        assertThat(result).isInstanceOfSatisfying(GuestRejected.class,
                rejected -> assertThat(rejected.reason()).isEqualTo("USER_BLOCKED"));
    }

    @Test
    void unknownGuestIsRejected() {
        UUID guestId = UUID.randomUUID();
        when(userRepository.findById(guestId)).thenReturn(Optional.empty());

        ReservationEvent result = service.verify(requestFor(guestId));

        assertThat(result).isInstanceOfSatisfying(GuestRejected.class,
                rejected -> assertThat(rejected.reason()).isEqualTo("USER_NOT_FOUND"));
    }
}