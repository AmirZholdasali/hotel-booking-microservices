package com.hotelbooking.reservation.web;

import com.hotelbooking.common.security.JwtSecurityAutoConfiguration;
import com.hotelbooking.reservation.application.ReservationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReservationController.class)
@Import(JwtSecurityAutoConfiguration.class)
@TestPropertySource(properties = "app.jwt.secret=reservation-test-only-secret-1234567890")
class ReservationControllerTests {

    private static final String CREATE_BODY = """
            {
              "roomId": "00000000-0000-4000-8000-000000000101",
              "checkIn": "2030-01-10",
              "checkOut": "2030-01-12"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReservationService reservations;

    @Test
    void createWithoutTokenReturns401() throws Exception {
        mockMvc.perform(post("/api/v1/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_BODY))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(reservations);
    }

    @Test
    void createAsStaffReturns403() throws Exception {
        mockMvc.perform(post("/api/v1/reservations")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_STAFF")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_BODY))
                .andExpect(status().isForbidden());

        verifyNoInteractions(reservations);
    }
}