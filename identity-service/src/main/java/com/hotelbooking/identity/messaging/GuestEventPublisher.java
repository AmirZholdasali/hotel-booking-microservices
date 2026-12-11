package com.hotelbooking.identity.messaging;

import com.hotelbooking.common.event.ReservationEvent;

public interface GuestEventPublisher {

    void publish(ReservationEvent event);
}