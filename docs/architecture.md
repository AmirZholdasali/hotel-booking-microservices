# Architecture

## Domain: Hotel booking

Guests book hotel rooms for selected dates. A reservation is confirmed after a successful
simulated payment and cancelled if the payment is declined.

## Context map

```mermaid
flowchart LR
    I["Identity<br/>users, roles, tokens"]
    R["Reservations<br/>reservations, booked dates, statuses"]
    M["Rooms and Pricing<br/>rooms, room types, prices"]
    P["Payments and Invoices<br/>payments, invoices"]

    I -. "user id and roles in JWT" .-> R
    I -. "JWT" .-> M
    I -. "JWT" .-> P
    R -- "REST: get room and price" --> M
    R -- "Kafka: ReservationCreated" --> P
    P -- "Kafka: PaymentCompleted / PaymentDeclined" --> R
```

Each service owns its data. No service reads another service's database.
Dotted lines show identity data carried in the token, not REST calls: each service validates the token itself.

## Events

| Event | Producer -> Consumer | Topic | Key | Fields |
|---|---|---|---|---|
| ReservationCreated | reservation-service -> payment-service | reservation-events | reservationId | eventId, occurredAt, reservationId, guestId, amount, currency, testPaymentMethod |
| PaymentCompleted | payment-service -> reservation-service | payment-events | reservationId | eventId, occurredAt, reservationId, paymentId |
| PaymentDeclined | payment-service -> reservation-service | payment-events | reservationId | eventId, occurredAt, reservationId, paymentId, reason |

`testPaymentMethod` is a fake value for the demo (for example `TEST_DECLINE`). No real card data is used.
Every consumer will have a retry policy and a dead-letter topic.

## REST calls between services

| Caller -> Callee | Request | Purpose | Response | Failure handling |
|---|---|---|---|---|
| reservation-service -> room-service | GET /api/v1/rooms/{roomId} | Check the room and get its price before creating a reservation | roomId, capacity, pricePerNight, currency, active | Connect and read timeouts, circuit breaker. Fallback: no reservation is created, the client gets 503 |

## Business flow

1. reservation-service gets the room and price from room-service.
2. It checks that the dates are free and creates a reservation with status PENDING.
3. It publishes ReservationCreated.
4. Success: payment-service publishes PaymentCompleted, the reservation becomes CONFIRMED.
5. Failure: payment-service publishes PaymentDeclined, the reservation becomes CANCELLED and the dates are free again (compensation).
