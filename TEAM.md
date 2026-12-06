# Team

Team of 2 members, agreed with the instructor. The system has 2 business services and an API gateway.
The platform and quality areas (roles C and D in the requirements) are split between the two members.

| Member | Role | Owned service | Owned cross-cutting areas |
|---|---|---|---|
| Amir Zholdassali | A, Security lead | identity-service | JWT issuing and validation, gateway auth filter, role and ownership rules in all services. Platform: Maven parent and common module, API gateway (correlation id, aggregated Swagger UI), Dockerfiles and Docker Compose |
| Tamirlan Mirgali | B, Integration lead | reservation-service | Kafka topics and event contracts, business flow and compensation, dead-letter handling. Quality: Testcontainers setup, Actuator and Prometheus metrics, logging format |