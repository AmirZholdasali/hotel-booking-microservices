package com.hotelbooking.reservation.observability;

import com.hotelbooking.reservation.application.ReservationCreated;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class ReservationMetrics {

    private final Counter createdReservations;

    public ReservationMetrics(MeterRegistry registry) {
        this.createdReservations = Counter.builder("reservations.created")
                .description("Reservations successfully created")
                .register(registry);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onReservationCreated(ReservationCreated event) {
        createdReservations.increment();
    }
}