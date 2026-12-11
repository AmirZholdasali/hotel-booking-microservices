package com.hotelbooking.reservation.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotelbooking.common.event.ReservationRequested;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Component
@ConditionalOnProperty(
        name = "app.reservation-kafka.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class ReservationOutboxPublisher {

    private final JdbcTemplate jdbcTemplate;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public ReservationOutboxPublisher(
            JdbcTemplate jdbcTemplate,
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedDelay = 1000)
    @Transactional(rollbackFor = JsonProcessingException.class)
    public void publishNext() throws JsonProcessingException {
        List<ReservationRequested> pending = jdbcTemplate.query("""
                SELECT event_id, reservation_id, guest_id, occurred_at
                FROM reservation_outbox
                ORDER BY occurred_at, event_id
                LIMIT 1
                FOR UPDATE SKIP LOCKED
                """, (row, rowNumber) -> new ReservationRequested(
                row.getObject("event_id", UUID.class),
                row.getTimestamp("occurred_at").toInstant(),
                row.getObject("reservation_id", UUID.class),
                row.getObject("guest_id", UUID.class)
        ));

        for (ReservationRequested event : pending) {
            String body = objectMapper.writeValueAsString(event);
            kafkaTemplate.send("reservation-events", event.messageKey(), body).join();

            jdbcTemplate.update(
                    "DELETE FROM reservation_outbox WHERE event_id = ?", event.eventId());
        }
    }
}