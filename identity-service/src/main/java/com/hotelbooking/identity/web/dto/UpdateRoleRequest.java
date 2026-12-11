package com.hotelbooking.identity.web.dto;

import com.hotelbooking.identity.domain.RoleName;
import jakarta.validation.constraints.NotNull;

public record UpdateRoleRequest(@NotNull RoleName role) {}
