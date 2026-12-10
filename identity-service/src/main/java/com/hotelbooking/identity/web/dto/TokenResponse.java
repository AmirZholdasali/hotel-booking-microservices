package com.hotelbooking.identity.web.dto;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
}