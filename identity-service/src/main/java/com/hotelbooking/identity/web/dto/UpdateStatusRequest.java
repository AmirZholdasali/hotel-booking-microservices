package com.hotelbooking.identity.web.dto;

import com.hotelbooking.identity.domain.UserStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(@NotNull UserStatus status) {}
