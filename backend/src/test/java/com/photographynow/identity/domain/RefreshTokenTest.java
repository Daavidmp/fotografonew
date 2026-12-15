package com.photographynow.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class RefreshTokenTest {

    private static final Instant NOW = Instant.parse("2026-12-15T10:00:00Z");
    private static final UserId USER = UserId.generate();

    @Test
    void a_new_token_is_valid_until_its_lifetime_ends() {
        RefreshToken token = RefreshToken.issue(USER, "hash", "iPhone", NOW, Duration.ofDays(30));

        assertThat(token.expiresAt()).isEqualTo(NOW.plus(Duration.ofDays(30)));
        assertThat(token.isRevoked()).isFalse();
        assertThat(token.isExpired(NOW)).isFalse();
        assertThat(token.isExpired(NOW.plus(Duration.ofDays(30)).minusSeconds(1))).isFalse();
        assertThat(token.isExpired(NOW.plus(Duration.ofDays(30)))).isTrue();
    }

    @Test
    void rejects_a_lifetime_that_is_not_positive() {
        assertThatThrownBy(() -> RefreshToken.issue(USER, "hash", null, NOW, Duration.ZERO)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RefreshToken.issue(USER, "hash", null, NOW, Duration.ofDays(-1))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void cuts_an_absurdly_long_user_agent() {
        RefreshToken token = RefreshToken.issue(USER, "hash", "x".repeat(5000), NOW, Duration.ofDays(1));

        assertThat(token.userAgent()).hasSize(300);
    }

    @Test
    void user_agent_is_optional() {
        assertThat(RefreshToken.issue(USER, "hash", null, NOW, Duration.ofDays(1)).userAgent()).isNull();
    }
}
