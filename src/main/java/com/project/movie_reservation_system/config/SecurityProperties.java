package com.project.movie_reservation_system.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

@Validated
@ConfigurationProperties("app.security")
public record SecurityProperties(
        @NotNull @Valid Jwt jwt,
        @NotNull Duration refreshTokenTtl,
        @NotNull @Valid Lockout lockout,
        @NotNull List<String> corsAllowedOrigins,
        @NotNull @Valid SuperAdmin superAdmin
) {
    public record Jwt(@NotBlank String secret, @NotBlank String issuer, @NotNull Duration accessTokenTtl) {
    }

    public record Lockout(@Min(3) int maxAttempts, @NotNull Duration duration) {
    }

    public record SuperAdmin(@NotBlank String username, @NotBlank String email, String password) {
    }
}
