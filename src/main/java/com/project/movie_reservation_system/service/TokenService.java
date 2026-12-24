package com.project.movie_reservation_system.service;

import com.project.movie_reservation_system.config.SecurityProperties;
import com.project.movie_reservation_system.dto.AuthResponseDto;
import com.project.movie_reservation_system.entity.RefreshToken;
import com.project.movie_reservation_system.entity.User;
import com.project.movie_reservation_system.exception.InvalidTokenException;
import com.project.movie_reservation_system.repository.RefreshTokenRepository;
import com.project.movie_reservation_system.repository.UserRepository;
import com.project.movie_reservation_system.security.SecurityAuditLogger;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

import static com.project.movie_reservation_system.constant.ExceptionMessages.INVALID_REFRESH_TOKEN;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenService {

    private static final int TOKEN_BYTES = 32;

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final SecurityProperties properties;
    private final SecurityAuditLogger auditLogger;
    private final Clock clock;
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public AuthResponseDto issueTokens(User user) {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        String refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant now = clock.instant();
        refreshTokenRepository.save(RefreshToken.builder()
                .user(user)
                .tokenHash(hash(refreshToken))
                .createdAt(now)
                .expiresAt(now.plus(properties.refreshTokenTtl()))
                .build());
        return new AuthResponseDto(jwtService.generateToken(user), refreshToken, "Bearer", jwtService.expiresInSeconds());
    }

    @Transactional(noRollbackFor = InvalidTokenException.class)
    public AuthResponseDto refresh(String refreshToken) {
        RefreshToken stored = refreshTokenRepository.findByTokenHashForUpdate(hash(refreshToken))
                .orElseThrow(TokenService::invalidToken);
        User user = stored.getUser();
        if (stored.getUsedAt() != null) {
            auditLogger.log("REFRESH_TOKEN_REUSED", user.getUsername());
            endAllSessions(user);
            throw invalidToken();
        }
        Instant now = clock.instant();
        if (!stored.getExpiresAt().isAfter(now) || !user.isEnabled()) {
            throw invalidToken();
        }
        stored.setUsedAt(now);
        return issueTokens(user);
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshTokenRepository.deleteByTokenHash(hash(refreshToken));
    }

    @Transactional
    public void endAllSessions(User user) {
        user.invalidateTokens();
        userRepository.saveAndFlush(user);
        refreshTokenRepository.deleteAllForUser(user.getId());
    }

    @Scheduled(cron = "0 30 3 * * *")
    @Transactional
    public void deleteExpiredTokens() {
        int deleted = refreshTokenRepository.deleteExpired(clock.instant());
        log.info("Deleted {} expired refresh tokens", deleted);
    }

    private static InvalidTokenException invalidToken() {
        return new InvalidTokenException(INVALID_REFRESH_TOKEN, HttpStatus.UNAUTHORIZED);
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
