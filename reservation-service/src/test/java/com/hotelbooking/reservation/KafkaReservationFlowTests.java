package com.hotelbooking.reservation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotelbooking.common.event.GuestRejected;
import com.hotelbooking.common.event.GuestVerified;
import com.hotelbooking.common.event.ReservationEvent;
import com.hotelbooking.common.event.ReservationRequested;
import com.hotelbooking.reservation.application.ReservationService;
import com.hotelbooking.reservation.domain.DateRange;
import com.hotelbooking.reservation.domain.ReservationStatus;
import com.hotelbooking.reservation.persistence.ReservationRepository;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.StreamSupport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest(properties = {
        "app.jwt.secret=reservation-test-only-secret-1234567890",
        "app.reservation-kafka.enabled=true"
})
@Import(KafkaReservationFlowTests.Topics.class)
@Testcontainers
class KafkaReservationFlowTests {

    private static final UUID ROOM_ID =
            UUID.fromString("00000000-0000-4000-8000-000000000101");

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:3.8.0");

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
    }

    @Autowired
    private ReservationService service;

    @Autowired
    private ReservationRepository reservations;

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void publishesRequestAndConfirmsReservationAfterGuestVerified() throws Exception {
        UUID guestId = UUID.randomUUID();
        UUID reservationId = createReservation(guestId, LocalDate.of(2030, 1, 10));

        assertPublishedRequest(reservationId, guestId);

        publishGuestReply(new GuestVerified(
                UUID.randomUUID(), Instant.now(), reservationId, guestId));

        assertStatusEventually(reservationId, ReservationStatus.CONFIRMED);
    }

    @Test
    void cancelsReservationAfterGuestRejected() throws Exception {
        UUID guestId = UUID.randomUUID();
        UUID reservationId = createReservation(guestId, LocalDate.of(2030, 2, 10));

        assertPublishedRequest(reservationId, guestId);

        publishGuestReply(new GuestRejected(
                UUID.randomUUID(), Instant.now(), reservationId, guestId, "USER_BLOCKED"));

        assertStatusEventually(reservationId, ReservationStatus.CANCELLED);
    }

    private UUID createReservation(UUID guestId, LocalDate checkIn) {
        UUID id = service.create(ROOM_ID, guestId, new DateRange(checkIn, checkIn.plusDays(2)));
        assertThat(reservations.findById(id).orElseThrow().getStatus())
                .isEqualTo(ReservationStatus.PENDING);
        return id;
    }

    private void assertPublishedRequest(UUID reservationId, UUID guestId) throws Exception {
        Map<String, Object> properties = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG, "reservation-test-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class
        );

        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(properties)) {
            consumer.subscribe(List.of("reservation-events"));

            ConsumerRecord<String, String> record = await()
                    .pollInSameThread()
                    .atMost(Duration.ofSeconds(30))
                    .until(() -> StreamSupport.stream(
                                    consumer.poll(Duration.ofMillis(500)).spliterator(), false)
                            .filter(message -> reservationId.toString().equals(message.key()))
                            .findFirst(), result -> result.isPresent())
                    .orElseThrow();

            ReservationRequested event =
                    objectMapper.readValue(record.value(), ReservationRequested.class);
            assertThat(event.reservationId()).isEqualTo(reservationId);
            assertThat(event.guestId()).isEqualTo(guestId);
        }
    }

    private void publishGuestReply(ReservationEvent event) throws Exception {
        var record = new ProducerRecord<>(
                "guest-events", event.messageKey(), objectMapper.writeValueAsString(event)
        );
        record.headers().add(
                "__TypeId__", event.getClass().getName().getBytes(StandardCharsets.UTF_8)
        );
        kafkaTemplate.send(record).get(10, TimeUnit.SECONDS);
    }

    private void assertStatusEventually(UUID reservationId, ReservationStatus expected) {
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(reservations.findById(reservationId).orElseThrow().getStatus())
                        .isEqualTo(expected));
    }

    @TestConfiguration
    static class Topics {

        @Bean
        NewTopic reservationEventsForTest() {
            return TopicBuilder.name("reservation-events").partitions(1).replicas(1).build();
        }

        @Bean
        NewTopic guestEventsForTest() {
            return TopicBuilder.name("guest-events").partitions(1).replicas(1).build();
        }
    }
}