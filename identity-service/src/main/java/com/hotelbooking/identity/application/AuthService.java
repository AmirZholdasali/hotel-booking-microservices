package com.hotelbooking.identity.application;

import com.hotelbooking.identity.domain.Role;
import com.hotelbooking.identity.domain.RoleName;
import com.hotelbooking.identity.domain.User;
import com.hotelbooking.identity.persistence.RoleRepository;
import com.hotelbooking.identity.persistence.UserRepository;
import com.hotelbooking.identity.web.dto.LoginRequest;
import com.hotelbooking.identity.web.dto.RegisterRequest;
import com.hotelbooking.identity.web.dto.TokenResponse;
import com.hotelbooking.identity.web.dto.UserResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final JwtService jwtService;

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    public AuthService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder,
                       UserMapper userMapper,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.userMapper = userMapper;
        this.jwtService = jwtService;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        Role guestRole = roleRepository.findByName(RoleName.GUEST)
                .orElseThrow(() -> new IllegalStateException("GUEST role is missing"));
        User user = User.register(email, passwordEncoder.encode(request.password()), guestRole);
        userRepository.save(user);
        return userMapper.toResponse(user);
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        User user = userRepository.findByEmail(email)
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        if (!user.canLogIn()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User is blocked");
        }
        log.info("User {} logged in", user.getId());
        return jwtService.issue(user);
    }
}