package com.project.movie_reservation_system.seeder;

import com.project.movie_reservation_system.config.SecurityProperties;
import com.project.movie_reservation_system.entity.User;
import com.project.movie_reservation_system.enums.Role;
import com.project.movie_reservation_system.repository.RefreshTokenRepository;
import com.project.movie_reservation_system.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class SuperAdminSeeder implements ApplicationRunner {

    private static final String OLD_USERNAME = "super_user";
    private static final String OLD_PASSWORD = "super_password";
    private static final int MIN_PASSWORD_LENGTH = 12;

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityProperties properties;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        userRepository.findByUsernameIgnoreCase(OLD_USERNAME)
                .filter(user -> passwordEncoder.matches(OLD_PASSWORD, user.getPassword()))
                .ifPresent(this::replaceOldPassword);

        SecurityProperties.SuperAdmin superAdmin = properties.superAdmin();
        if (userRepository.existsByRole(Role.SUPER_ADMIN)) {
            return;
        }
        userRepository.save(User.builder()
                .role(Role.SUPER_ADMIN)
                .username(superAdmin.username())
                .email(superAdmin.email())
                .firstName("Super")
                .lastName("Admin")
                .password(passwordEncoder.encode(configuredPassword()))
                .build());
        log.info("Created super admin '{}'", superAdmin.username());
    }

    private void replaceOldPassword(User user) {
        user.setPassword(passwordEncoder.encode(configuredPassword()));
        user.invalidateTokens();
        refreshTokenRepository.deleteAllForUser(user.getId());
        log.warn("'{}' still had the publicly known default password; it was replaced with SUPER_ADMIN_PASSWORD",
                user.getUsername());
    }

    private String configuredPassword() {
        String password = properties.superAdmin().password();
        if (password == null || password.length() < MIN_PASSWORD_LENGTH || password.equals(OLD_PASSWORD)) {
            throw new IllegalStateException(
                    "Set SUPER_ADMIN_PASSWORD to a private password of at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        return password;
    }
}
