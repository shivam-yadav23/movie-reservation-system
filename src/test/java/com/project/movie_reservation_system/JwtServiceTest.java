package com.project.movie_reservation_system;

import com.project.movie_reservation_system.config.SecurityProperties;
import com.project.movie_reservation_system.entity.User;
import com.project.movie_reservation_system.service.JwtService;
import io.jsonwebtoken.security.WeakKeyException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
    private static final String KEY = "0123456789abcdef0123456789abcdef";

    private final User user = User.builder().id(7).tokenVersion(3).build();

    private static JwtService service(String key, String issuer, Instant now) {
        String secret = Base64.getEncoder().encodeToString(key.getBytes());
        return new JwtService(new SecurityProperties(
                new SecurityProperties.Jwt(secret, issuer, Duration.ofMinutes(15)), null, null, null, null),
                Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test
    void readsBackItsOwnTokenEvenAfterARestart() {
        String token = service(KEY, "app", NOW).generateToken(user);
        assertThat(service(KEY, "app", NOW.plusSeconds(60)).parse(token)).contains(new JwtService.ParsedToken(7, 3));
    }

    @Test
    void rejectsExpiredForeignAndUnsignedTokens() {
        String token = service(KEY, "app", NOW).generateToken(user);
        assertThat(service(KEY, "app", NOW.plus(Duration.ofMinutes(16))).parse(token)).isEmpty();
        assertThat(service(KEY.toUpperCase(), "app", NOW).parse(token)).isEmpty();
        assertThat(service(KEY, "other", NOW).parse(token)).isEmpty();

        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        String unsigned = encoder.encodeToString("{\"alg\":\"none\"}".getBytes()) + "."
                + encoder.encodeToString("{\"sub\":\"7\",\"iss\":\"app\",\"ver\":3}".getBytes()) + ".";
        assertThat(service(KEY, "app", NOW).parse(unsigned)).isEmpty();
    }

    @Test
    void refusesAWeakKey() {
        assertThatThrownBy(() -> service("short", "app", NOW)).isInstanceOf(WeakKeyException.class);
    }
}
