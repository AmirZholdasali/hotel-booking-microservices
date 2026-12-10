package com.hotelbooking.identity.application;

import com.hotelbooking.identity.domain.User;
import com.hotelbooking.identity.web.dto.UserResponse;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getRole().getName().name(),
                user.getStatus().name(),
                user.getCreatedAt());
    }
}