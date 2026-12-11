# Architecture

## Domain: Hotel booking

Guests book hotel rooms for selected dates. Staff manage rooms and see all reservations.
A reservation is confirmed after the guest account is verified and is cancelled otherwise.

## Scope

Two business services behind one API gateway:

- identity-service (owner A): users, roles, login, JWT.
- reservation-service (owner B): rooms and reservations. Rooms live here because a reservation cannot exist without a room.

Each service has its own database and its own Flyway migrations. No service reads another service's tables.

## Context map

```mermaid
flowchart LR
    CL["Client"] --> GW["API Gateway<br/>JWT check, routing, correlation id"]
    GW --> ID["identity-service<br/>users, roles, tokens"]
    GW --> RS["reservation-service<br/>rooms, reservations"]
    RS -->|"REST with circuit breaker: guest info"| ID
    RS -->|"Kafka: ReservationRequested"| ID
    ID -->|"Kafka: GuestVerified / GuestRejected"| RS
```

## identity-service (owner A)

Entities: `Role` (id, name) one-to-many `User` (id, email, passwordHash, status ACTIVE or BLOCKED, createdAt).
Roles: GUEST, STAFF, ADMIN.

| Endpoint | Access | Purpose |
|---|---|---|
| POST /api/v1/auth/register | public | Register a guest, 201 with Location |
| POST /api/v1/auth/login | public | Returns a JWT access token |
| GET /api/v1/users/me | any logged-in user | Own profile |
| GET /api/v1/users | ADMIN | Paged search, filters: role, status, email |
| GET /api/v1/users/{id} | STAFF, ADMIN | User info (also called by reservation-service) |
| PATCH /api/v1/users/{id}/status | ADMIN | Block or unblock a user |
| PATCH /api/v1/users/{id}/role | ADMIN | Change role |

Domain rule (unit tested): a blocked user cannot log in, and an admin cannot block themselves.
Seed migration: demo users with roles GUEST, STAFF, ADMIN (listed in README).

## reservation-service (owner B)

Entities: `Room` (id, number, type, capacity, pricePerNight, active, version) one-to-many `Reservation`
(id, room, guestId, checkIn, checkOut, status PENDING, CONFIRMED or CANCELLED, totalPrice, version).
Value objects: `DateRange`, `Money`.

| Endpoint | Access | Purpose |
|---|---|---|
| GET /api/v1/rooms | logged-in users | Paged search, filters: type, capacity, max price, free between two dates |
| GET /api/v1/rooms/{id} | logged-in users | Room details |
| POST /api/v1/rooms | STAFF, ADMIN | Create a room |
| PUT /api/v1/rooms/{id} | STAFF, ADMIN | Update a room |
| POST /api/v1/reservations | GUEST | Create a reservation (status PENDING), 201 with Location |
| GET /api/v1/reservations | logged-in users | Paged list: a guest sees only own, staff see all. Filters: status, dates |
| GET /api/v1/reservations/{id} | owner, STAFF, ADMIN | One reservation, other guests get 403 |
| POST /api/v1/reservations/{id}/cancel | owner, STAFF, ADMIN | Cancel a reservation |

Domain rules (enforced in the domain layer, unit tested):

- checkOut is after checkIn; totalPrice is nights times pricePerNight.
- Two reservations of one room cannot overlap in dates while they are PENDING or CONFIRMED. A CANCELLED reservation frees the dates.
- A reservation can be cancelled only before check-in and only if it is not already cancelled.

Double booking: `Room` has `@Version`. Creating a reservation reads the room with an optimistic force-increment lock,
so two simultaneous bookings of one room cannot both commit; the loser gets 409.

## Business flow over Kafka

| Event | Producer to consumer | Topic | Key | Fields |
|---|---|---|---|---|
| ReservationRequested | reservation-service to identity-service | reservation-events | reservationId | eventId, occurredAt, reservationId, guestId |
| GuestVerified | identity-service to reservation-service | guest-events | reservationId | eventId, occurredAt, reservationId, guestId |
| GuestRejected | identity-service to reservation-service | guest-events | reservationId | eventId, occurredAt, reservationId, guestId, reason |

Event classes live in `common`. Every consumer has a retry policy (3 attempts with backoff) and a dead-letter topic
(`reservation-events.DLT`, `guest-events.DLT`).

Success path:

1. A guest calls POST /reservations. reservation-service saves the reservation as PENDING and publishes ReservationRequested.
2. identity-service checks that the user exists and is ACTIVE, and publishes GuestVerified.
3. reservation-service sets the reservation to CONFIRMED.

Failure path (compensation), triggered on demand for the demo:

1. An admin blocks the guest. The guest's token is still valid until it expires.
2. The guest creates a reservation. It is saved as PENDING and ReservationRequested is published.
3. identity-service publishes GuestRejected with reason USER_BLOCKED.
4. reservation-service sets the reservation to CANCELLED, and the dates are free again.

## Synchronous REST call with circuit breaker

| Caller to callee | Request | Purpose | Failure handling |
|---|---|---|---|
| reservation-service to identity-service | GET /api/v1/users/{id} | Add the guest email to reservations shown to STAFF and ADMIN | Connect and read timeouts, Resilience4j circuit breaker. Fallback: the reservation is returned without guest email |

Demo: stop identity-service, the staff list still works without emails; start it again and emails come back.

## Security

- identity-service issues JWT (HS256, key from the environment variable JWT_SECRET, short expiry). Claims: user id, email, role.
- The gateway rejects missing or invalid tokens and forwards the token. Every service validates the token itself.
- Roles GUEST, STAFF, ADMIN with method-level rules. Ownership rule: a guest sees and cancels only their own reservations.
- Passwords are hashed with BCrypt. CORS allows one named front-end origin.

## Infrastructure

| Component | Notes |
|---|---|
| gateway | Spring Cloud Gateway, the only entry point (port 8080) |
| identity-service, reservation-service | Not published on host ports except for debugging |
| PostgreSQL | One container, two databases (identity, reservation) with separate users, created by an init script in `infra/` |
| Kafka | One broker |
| Prometheus | Scrapes the gateway and both services. Custom business metric: reservations created |

Everything starts with `cp .env.example .env && docker compose up --build`. Secrets come from environment variables, never from Git.

## Bounded contexts

- **Identity context** (identity-service): who a person is, which role they have, whether the account is active.
- **Reservation context** (reservation-service): rooms, dates, reservations and their statuses.
  The contexts share no tables. Reservation refers to a user only by `guestId` (UUID). Identity is upstream:
  it answers `ReservationRequested` events and exposes `GET /api/v1/users/{id}` for queries.

## Token contract

HS256 JWT in `Authorization: Bearer`. Claims: `sub` = user UUID, `email`, `role` = GUEST, STAFF or ADMIN,
`iat`, `exp` (30 minutes). Authorities in Spring Security: `ROLE_GUEST`, `ROLE_STAFF`, `ROLE_ADMIN`.

## Kafka message contract

Key: `reservationId` as a string. Value: JSON of the event class from `common`. Header `__TypeId__`:
full class name. `GuestRejected.reason`: `USER_BLOCKED` or `USER_NOT_FOUND`.
Consumers retry 3 times and publish failed messages to `<topic>.DLT`.

## Glossary (ubiquitous language)

| Term | Meaning |
|---|---|
| Guest | A user with role GUEST who books rooms |
| Staff | A user with role STAFF who manages rooms and sees all reservations |
| Admin | A user with role ADMIN who manages users (block, unblock, change role) |
| Blocked user | A user with status BLOCKED: cannot log in, reservations are rejected |
| Reservation | A request to occupy a room for a date range; statuses PENDING, CONFIRMED, CANCELLED |
| Guest verification | Identity checks that the guest exists and is ACTIVE |
| Compensation | Cancelling a PENDING reservation after `GuestRejected` |
| Correlation id | `X-Correlation-Id` set by the gateway to follow one request across services |
| Dead-letter topic | Topic `<name>.DLT` holding messages that failed after all retries |