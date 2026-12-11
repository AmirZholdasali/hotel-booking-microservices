package com.hotelbooking.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "app.jwt.secret=test-only-secret-test-only-secret-1234")
class GatewayApplicationTests {

    @Test
    void contextLoads() {
    }
}
