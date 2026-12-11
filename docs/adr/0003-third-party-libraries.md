# ADR 0003: Third-party libraries beyond Spring Boot

Status: accepted, 2026-12-11

| Library | Where | Why |
|---|---|---|
| Spring Security OAuth2 Resource Server and JOSE (Nimbus) | common, identity, gateway | Standard way to issue and verify JWT with HS256 |
| Flyway and PostgreSQL JDBC driver | identity, reservation | Versioned migrations and the database driver |
| pgcrypto (PostgreSQL extension) | identity seed migration | Creates BCrypt hashes for demo users inside the migration |
| Spring for Apache Kafka | identity, reservation | Producers, consumers, retry and dead-letter recoverer |
| Resilience4j | reservation | Circuit breaker for the call to identity |
| Micrometer Prometheus registry | all services | Metrics endpoint scraped by Prometheus |
| Testcontainers (PostgreSQL, Kafka) | tests | Real database and broker in integration tests |
| Awaitility (comes with Spring Boot Test) | tests | Waits for asynchronous Kafka results |