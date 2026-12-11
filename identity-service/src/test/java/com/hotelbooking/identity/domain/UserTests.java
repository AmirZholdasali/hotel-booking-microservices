package com.hotelbooking.identity.domain;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserTests {

    private final Role role = new Role();

    @Test
    void blockedUserCannotLogIn() {
        User user = User.register("a@test.com", "hash", role);

        user.block(UUID.randomUUID());

        assertThat(user.canLogIn()).isFalse();
    }

    @Test
    void userCannotBlockThemselves() {
        User user = User.register("a@test.com", "hash", role);

        assertThatThrownBy(() -> user.block(user.getId()))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void unblockedUserCanLogInAgain() {
        User user = User.register("a@test.com", "hash", role);
        user.block(UUID.randomUUID());

        user.unblock();

        assertThat(user.canLogIn()).isTrue();
    }
}