# Hotel Booking Microservices

Endterm group project for Spring Backend Framework. Guests book hotel rooms; a reservation is
confirmed only after the guest account is verified over Kafka, and cancelled otherwise.

- Team: [TEAM.md](TEAM.md)
- Design: [docs/architecture.md](docs/architecture.md)
- Success and failure flows: [docs/flow.md](docs/flow.md)
- Decisions: [docs/adr](docs/adr)

## Services

| Service | Port | Purpose |
|---|---|---|
| gateway | 8080 (published) | Only entry point: JWT check, routing, correlation id, CORS |
| identity-service | 8081 (internal) | Users, roles, login, JWT, guest verification over Kafka |
| reservation-service | 8082 (internal) | Rooms and reservations |
| PostgreSQL | 5432 (published for debugging) | Databases `identity` and `reservation`, separate users |
| Kafka | 9092 (published for debugging) | Topics `reservation-events`, `guest-events` and their `.DLT` |
| Prometheus | 9090 (published) | Scrapes gateway and both services |

## Run everything

Requirements: Docker Desktop. For running tests locally also JDK 21 and Maven.

```
cp .env.example .env        # Windows: copy .env.example .env
# edit .env: set all passwords and JWT_SECRET (at least 32 characters)
docker compose up --build
```

The first build takes several minutes. Check that all containers are healthy:

```
docker compose ps
```

Entry point: `http://localhost:8080`. Prometheus: `http://localhost:9090` (Status, Targets).
If port 5432 or 9092 is busy on your machine, change `POSTGRES_HOST_PORT` in `.env`.

## Demo users

Created by the Flyway seed migration of identity-service. For demo only.

| Role | Email | Password |
|---|---|---|
| GUEST | guest@hotel.test | Guest12345 |
| STAFF | staff@hotel.test | Staff12345 |
| ADMIN | admin@hotel.test | Admin12345 |

## Try it

Request collections for IntelliJ HTTP Client are in [http/](http/): `gateway.http` (through the gateway),
`identity.http`, `reservation.http`.

```
curl -X POST http://localhost:8080/api/v1/auth/login -H "Content-Type: application/json" \
  -d "{\"email\":\"admin@hotel.test\",\"password\":\"Admin12345\"}"
```

Use the returned `accessToken` as `Authorization: Bearer <token>`. Without a token the gateway
answers 401; with a role that is not allowed the service answers 403.

Demo scenario: login as each role, show 401 and 403, create a reservation as a guest (success path),
block the guest as admin and create another reservation (failure path, reservation becomes CANCELLED),
stop reservation-service or identity-service to see the circuit breaker fallback, send a malformed event
to `reservation-events` and read it in `reservation-events.DLT` (commands are in [docs/flow.md](docs/flow.md)).

## Tests

```
mvn verify
```

Runs unit tests (Mockito), controller slice tests (401/403) and Testcontainers integration tests
(PostgreSQL, Kafka). Docker must be running.

## Local development (without Docker for the apps)

Start only the infrastructure: `docker compose up -d postgres kafka`. Run each application from the IDE with
environment variables `JWT_SECRET`, `IDENTITY_DB_PASSWORD` (identity) and, if your Postgres port differs,
`IDENTITY_DB_URL`.

## Layout

```
common/               shared error handler, event classes, JWT security auto-configuration
gateway/              Spring Cloud Gateway
identity-service/     users, roles, tokens
reservation-service/  rooms and reservations
infra/                database init script, prometheus.yml
docs/                 architecture, flow, ADRs
http/                 request collections
```

## Notes

- All secrets come from environment variables; `.env` is not committed, `.env.example` is.
- Dockerfile structure (multi-stage build) follows the pattern from Practice 8.