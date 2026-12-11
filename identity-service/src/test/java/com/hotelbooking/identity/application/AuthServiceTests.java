package com.hotelbooking.identity.application;

import com.hotelbooking.identity.domain.Role;
import com.hotelbooking.identity.domain.RoleName;
import com.hotelbooking.identity.domain.User;
import com.hotelbooking.identity.persistence.RoleRepository;
import com.hotelbooking.identity.persistence.UserRepository;
import com.hotelbooking.identity.web.dto.LoginRequest;
import com.hotelbooking.identity.web.dto.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTests {

    @Mock UserRepository userRepository;
    @Mock RoleRepository roleRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock UserMapper userMapper;
    @Mock JwtService jwtService;
    @Mock Role role;
    @InjectMocks AuthService authService;

    @Test
    void registerStoresNormalizedEmailAndHashedPassword() {
        when(userRepository.existsByEmail("a@test.com")).thenReturn(false);
        when(roleRepository.findByName(RoleName.GUEST)).thenReturn(Optional.of(role));
        when(passwordEncoder.encode("Passw0rd123")).thenReturn("hashed");

        authService.register(new RegisterRequest(" A@Test.com ", "Passw0rd123"));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("a@test.com");
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("hashed");
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmail("a@test.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("a@test.com", "Passw0rd123")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verify(userRepository, never()).save(any());
    }

    @Test
    void loginFailsWithWrongPassword() {
        User user = User.register("a@test.com", "hash", role);
        when(userRepository.findByEmail("a@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("a@test.com", "wrong")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void loginIsForbiddenForBlockedUser() {
        User user = User.register("a@test.com", "hash", role);
        user.block(UUID.randomUUID());
        when(userRepository.findByEmail("a@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Passw0rd123", "hash")).thenReturn(true);

        assertThatThrownBy(() -> authService.login(new LoginRequest("a@test.com", "Passw0rd123")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
    }
}