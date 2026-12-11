package com.hotelbooking.identity;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.password=test",
        "app.jwt.secret=test-only-secret-test-only-secret-1234",
        "spring.kafka.listener.auto-startup=false",
        "spring.kafka.admin.auto-create=false"
})
@Testcontainers
class IdentityServiceApplicationTests {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    private final JdbcTemplate jdbcTemplate;

    @Autowired
    IdentityServiceApplicationTests(JdbcTemplate jdbcTemplate) {this.jdbcTemplate = jdbcTemplate;}

    @Test
    void seedsThreeRoles() {
        Integer count = jdbcTemplate.queryForObject("select count(*) from roles", Integer.class);

        assertThat(count).isEqualTo(3);
    }
}
