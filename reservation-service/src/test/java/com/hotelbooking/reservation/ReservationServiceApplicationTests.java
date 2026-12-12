package com.hotelbooking.reservation;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "app.jwt.secret=reservation-test-only-secret-1234567890",
        "app.reservation-kafka.enabled=false"
})
@AutoConfigureObservability
@Testcontainers
class ReservationServiceApplicationTests {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    private final EntityManager entityManager;

    @Autowired
    ReservationServiceApplicationTests(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Test
    void loadsSeedRoomWithUuidAfterApplyingMigrations() {
        UUID roomId = entityManager.createQuery(
                        "select r.id from Room r where r.number = :number", UUID.class)
                .setParameter("number", "101")
                .getSingleResult();

        assertThat(roomId)
                .isEqualTo(UUID.fromString("00000000-0000-4000-8000-000000000101"));
    }

    @Test
    void exposesReservationsCreatedCounter(
            @Autowired PrometheusMeterRegistry prometheusRegistry
    ) {
        assertThat(prometheusRegistry.scrape()).contains("reservations_total ");
    }
}