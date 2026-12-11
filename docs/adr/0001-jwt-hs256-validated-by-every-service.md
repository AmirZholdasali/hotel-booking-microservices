# ADR 0001: HS256 access tokens validated by every service

Status: accepted, 2026-12-11

## Context
identity-service logs users in and issues tokens. The gateway and both services must trust them,
and the course asks that every service validates the token itself.

## Decision
- identity-service issues a JWT signed with HS256. The key comes from the environment variable `JWT_SECRET`.
- Claims: `sub` (user UUID), `email`, `role` (GUEST, STAFF or ADMIN), `iat`, `exp` (30 minutes).
- The gateway rejects missing or invalid tokens before routing. Each servlet service validates the token again
  with Spring Security OAuth2 Resource Server. Shared code (decoder, role mapping, `@PreAuthorize` support)
  lives in `common` as a Spring Boot auto-configuration enabled by the property `app.jwt.secret`.
- The `role` claim becomes the authority `ROLE_<role>`; ownership rules compare `sub` with the owner id.

## Consequences
- Simple: one shared secret, no key distribution service, no network call per request.
- A leaked secret allows forging tokens for any service; production would use RS256 with a public key.
- A token stays valid until it expires even if the user is blocked. That is why the reservation flow
  re-checks the guest over Kafka and can cancel the reservation (compensation).

## Alternatives considered
RS256 with a JWKS endpoint (more setup, bonus in the requirements); opaque tokens with introspection
(one network call per request); a custom JWT filter (more code than the standard resource server).