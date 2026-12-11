package com.hotelbooking.reservation.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotelbooking.common.event.GuestRejected;
import com.hotelbooking.common.event.GuestVerified;
import com.hotelbooking.reservation.domain.Reservation;
import com.hotelbooking.reservation.persistence.ReservationRepository;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Component
@ConditionalOnProperty(
        name = "app.reservation-kafka.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class GuestEventListener {

    private final ReservationRepository reservations;
    private final ObjectMapper objectMapper;

    public GuestEventListener(ReservationRepository reservations, ObjectMapper objectMapper) {
        this.reservations = reservations;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "guest-events")
    @Transactional
    public void onGuestEvent(ConsumerRecord<String, String> record) throws JsonProcessingException {
        Header typeHeader = record.headers().lastHeader("__TypeId__");
        if (typeHeader == null || typeHeader.value() == null) {
            throw new IllegalArgumentException("Guest event is missing __TypeId__");
        }

        String type = new String(typeHeader.value(), StandardCharsets.UTF_8);

        if (GuestVerified.class.getName().equals(type)) {
            GuestVerified event = objectMapper.readValue(record.value(), GuestVerified.class);
            findReservation(event.reservationId(), event.guestId()).confirmGuestVerification();
        } else if (GuestRejected.class.getName().equals(type)) {
            GuestRejected event = objectMapper.readValue(record.value(), GuestRejected.class);
            findReservation(event.reservationId(), event.guestId()).rejectGuestVerification();
        } else {
            throw new IllegalArgumentException("Unsupported guest event type: " + type);
        }
    }

    private Reservation findReservation(UUID reservationId, UUID guestId) {
        Reservation reservation = reservations.findById(reservationId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Reservation not found: " + reservationId));

        if (!reservation.getGuestId().equals(guestId)) {
            throw new IllegalArgumentException("Guest does not match reservation: " + reservationId);
        }

        return reservation;
    }
}