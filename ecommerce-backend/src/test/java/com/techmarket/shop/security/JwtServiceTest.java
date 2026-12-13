package com.techmarket.shop.security;

import com.techmarket.shop.config.AppProperties;
import com.techmarket.shop.domain.User;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {
    private static JwtService service(String secret) {
        return new JwtService(new AppProperties(null, "eur", null, new AppProperties.Jwt(secret, 30), null, null, null, null));
    }

    private static User user(long id) {
        User u = new User();
        u.setId(id);
        return u;
    }

    @Test
    void refusesMissingOrShortSecret() {
        assertThatThrownBy(() -> service("")).isInstanceOf(IllegalStateException.class).hasMessageContaining("JWT_SECRET");
        assertThatThrownBy(() -> service("too-short")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void roundTripsTheUserId() {
        JwtService jwt = service("a-secret-that-is-at-least-32-chars-long");
        assertThat(jwt.parseUserId(jwt.generate(user(42)))).contains(42L);
    }

    @Test
    void rejectsTamperedAndForeignTokens() {
        JwtService jwt = service("a-secret-that-is-at-least-32-chars-long");
        JwtService other = service("another-secret-that-is-32-chars-long!!");
        String token = jwt.generate(user(1));
        assertThat(jwt.parseUserId(token + "x")).isEmpty();
        assertThat(other.parseUserId(token)).isEmpty();
        assertThat(jwt.parseUserId("not-a-jwt")).isEmpty();
    }
}
