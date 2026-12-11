# ADR 0002: JSON events keyed by reservation id, retries and dead-letter topics

Status: accepted, 2026-12-11

## Context
The reservation process spans reservation-service and identity-service and needs a compensating action
when the guest cannot be verified.

## Decision
- Topics: `reservation-events` (ReservationRequested) and `guest-events` (GuestVerified, GuestRejected).
- Event classes live in `common`. Messages are JSON text; the header `__TypeId__` carries the class name so a
  standard Spring JSON deserializer can read them.
- The message key is `reservationId`, so all events of one reservation go to one partition and stay in order.
- Every consumer retries a failed message 3 times (1 second apart) and then publishes it unchanged to
  `<topic>.DLT`. Malformed messages end up there too.
- Failure path: identity answers `GuestRejected` with reason `USER_BLOCKED` or `USER_NOT_FOUND`;
  reservation-service cancels the reservation and the dates become free.

## Consequences
- Events are readable with console tools, which helps the demo.
- No schema registry: the event classes in `common` are the contract and must change compatibly.
- Delivery is at least once and consumers are not idempotent yet (outbox and idempotency are bonus items).

## Alternatives considered
Avro with a schema registry (extra infrastructure); synchronous REST for verification (the process would fail
whenever identity is down; REST is used only for queries).