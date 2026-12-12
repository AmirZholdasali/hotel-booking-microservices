package com.hotelbooking.reservation.integration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Optional;
import java.util.UUID;

@Component
public class IdentityGuestClient {

    private final RestClient client;
    private final CircuitBreaker circuitBreaker;

    public IdentityGuestClient(
            RestClient.Builder builder,
            CircuitBreakerFactory<?, ?> circuitBreakerFactory,
            @Value("${app.identity.base-url}") String baseUrl
    ) {
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(500);
        requestFactory.setReadTimeout(1000);

        this.client = builder.baseUrl(baseUrl).requestFactory(requestFactory).build();
        this.circuitBreaker = circuitBreakerFactory.create("guestEmail");
    }

    public Optional<String> findEmail(UUID guestId, String accessToken) {
        return circuitBreaker.run(
                () -> lookupEmail(guestId, accessToken),
                failure -> Optional.empty()
        );
    }

    private Optional<String> lookupEmail(UUID guestId, String accessToken) {
        try {
            GuestProfile guest = client.get()
                    .uri("/api/v1/users/{id}", guestId)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve()
                    .body(GuestProfile.class);

            return Optional.ofNullable(guest).map(GuestProfile::email);
        } catch (HttpClientErrorException.NotFound exception) {
            return Optional.empty();
        }
    }

    private record GuestProfile(String email) {
    }
}