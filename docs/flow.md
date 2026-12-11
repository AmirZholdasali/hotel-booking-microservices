# Business flow: reservation with guest verification

Every request enters through the gateway, which checks the JWT and adds `X-Correlation-Id`.

## Success path

```mermaid
sequenceDiagram
    actor Guest
    participant GW as gateway
    participant RS as reservation-service
    participant K as Kafka
    participant ID as identity-service
    Guest->>GW: POST /api/v1/reservations (JWT)
    GW->>RS: forward with token and correlation id
    RS->>RS: save reservation as PENDING
    RS->>K: ReservationRequested (key = reservationId)
    RS-->>Guest: 201 Created
    K->>ID: ReservationRequested
    ID->>ID: user exists and is ACTIVE
    ID->>K: GuestVerified
    K->>RS: GuestVerified
    RS->>RS: reservation becomes CONFIRMED
```

## Failure path (compensation)

```mermaid
sequenceDiagram
    actor Admin
    actor Guest
    participant RS as reservation-service
    participant K as Kafka
    participant ID as identity-service
    Admin->>ID: PATCH /api/v1/users/{id}/status BLOCKED
    Note over Guest: the old token is still valid until it expires
    Guest->>RS: POST /api/v1/reservations
    RS->>RS: save reservation as PENDING
    RS->>K: ReservationRequested
    K->>ID: ReservationRequested
    ID->>ID: user is BLOCKED
    ID->>K: GuestRejected (reason USER_BLOCKED)
    K->>RS: GuestRejected
    RS->>RS: reservation becomes CANCELLED, dates are free again
```

## Dead-letter demo

Send a malformed event and read it from the dead-letter topic (PowerShell):

```
'k2:this-is-not-json' | docker exec -i hotel-kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:19092 --topic reservation-events --property parse.key=true --property key.separator=:
docker exec hotel-kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:19092 --topic reservation-events.DLT --from-beginning --timeout-ms 10000
```

The message is retried 3 times and then appears in `reservation-events.DLT`.