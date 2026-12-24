package com.project.movie_reservation_system.service;

import com.project.movie_reservation_system.config.SecurityProperties;
import com.project.movie_reservation_system.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class LoginAttemptService {

    private final UserRepository userRepository;
    private final SecurityProperties properties;
    private final Clock clock;

    @Transactional
    public void recordFailure(String username) {
        Instant now = clock.instant();
        SecurityProperties.Lockout lockout = properties.lockout();
        userRepository.recordFailedLogin(username, lockout.maxAttempts(), now, now.plus(lockout.duration()));
    }

    @Transactional
    public void recordSuccess(long userId) {
        userRepository.clearFailedLogins(userId);
    }
}
