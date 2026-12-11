package com.hotelbooking.identity.application;

import com.hotelbooking.identity.domain.Role;
import com.hotelbooking.identity.domain.RoleName;
import com.hotelbooking.identity.domain.User;
import com.hotelbooking.identity.domain.UserStatus;
import com.hotelbooking.identity.persistence.RoleRepository;
import com.hotelbooking.identity.persistence.UserRepository;
import com.hotelbooking.identity.web.dto.UserResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserMapper userMapper;

    public UserService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       UserMapper userMapper) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userMapper = userMapper;
    }

    @Transactional(readOnly = true)
    public UserResponse getById(UUID id) {
        return userMapper.toResponse(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> search(RoleName role, UserStatus status, String email, Pageable pageable) {
        String pattern = (email == null || email.isBlank())
                ? "%"
                : "%" + email.trim().toLowerCase() + "%";
        return userRepository.search(role, status, pattern, pageable).map(userMapper::toResponse);
    }

    @Transactional
    public UserResponse updateStatus(UUID targetId, UserStatus newStatus, UUID actorId) {
        User user = findOrThrow(targetId);
        if (newStatus == UserStatus.BLOCKED) {
            user.block(actorId);
        } else {
            user.unblock();
        }
        return userMapper.toResponse(user);
    }

    @Transactional
    public UserResponse updateRole(UUID targetId, RoleName newRole) {
        User user = findOrThrow(targetId);
        Role role = roleRepository.findByName(newRole)
                .orElseThrow(() -> new IllegalStateException("Role is missing: " + newRole));
        user.changeRole(role);
        return userMapper.toResponse(user);
    }

    private User findOrThrow(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }
}