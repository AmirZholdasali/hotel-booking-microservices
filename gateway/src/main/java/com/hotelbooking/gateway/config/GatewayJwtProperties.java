package com.hotelbooking.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.jwt")
public record GatewayJwtProperties(String secret) {
}