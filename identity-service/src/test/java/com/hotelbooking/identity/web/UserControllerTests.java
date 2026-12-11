package com.hotelbooking.identity.web;

import com.hotelbooking.common.security.JwtSecurityAutoConfiguration;
import com.hotelbooking.identity.application.UserService;
import com.hotelbooking.identity.web.dto.UserResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import(JwtSecurityAutoConfiguration.class)
@TestPropertySource(properties = "app.jwt.secret=test-only-secret-test-only-secret-1234")
class UserControllerTests {

    private static final UUID USER_ID = UUID.fromString("11111111-1111-4111-8111-111111111111");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void meWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getUserAsGuestReturns403() throws Exception {
        mockMvc.perform(get("/api/v1/users/{id}", USER_ID)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_GUEST"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void getUserAsStaffReturns200() throws Exception {
        given(userService.getById(USER_ID)).willReturn(
                new UserResponse(USER_ID, "guest@hotel.test", "GUEST", "ACTIVE", Instant.now()));

        mockMvc.perform(get("/api/v1/users/{id}", USER_ID)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STAFF"))))
                .andExpect(status().isOk());
    }

    @Test
    void blockUserAsStaffReturns403() throws Exception {
        mockMvc.perform(patch("/api/v1/users/{id}/status", USER_ID)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STAFF")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"BLOCKED\"}"))
                .andExpect(status().isForbidden());
    }
}