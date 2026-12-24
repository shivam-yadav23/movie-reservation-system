package com.project.movie_reservation_system;

import com.project.movie_reservation_system.config.SecurityProperties;
import com.project.movie_reservation_system.entity.User;
import com.project.movie_reservation_system.enums.Role;
import com.project.movie_reservation_system.repository.RefreshTokenRepository;
import com.project.movie_reservation_system.seeder.SuperAdminSeeder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Transactional
class SuperAdminSeederTest extends ApiTestBase {

    @Autowired SuperAdminSeeder seeder;
    @Autowired RefreshTokenRepository refreshTokenRepository;
    @Autowired SecurityProperties properties;

    private User superAdmin() {
        return userRepository.findByUsernameIgnoreCase("super_user").orElseThrow();
    }

    @Test
    void replacesTheOldDefaultPassword() {
        superAdmin().setPassword(passwordEncoder.encode("super_password"));
        seeder.run(null);
        assertThat(passwordEncoder.matches("test-only-password-1", superAdmin().getPassword())).isTrue();
        assertThat(superAdmin().getTokenVersion()).isEqualTo(1);
    }

    @Test
    void leavesAnOwnPasswordAlone() {
        String before = superAdmin().getPassword();
        seeder.run(null);
        assertThat(superAdmin().getPassword()).isEqualTo(before);
    }

    @Test
    void refusesToStartWithoutAPrivatePassword() {
        userRepository.delete(superAdmin());
        userRepository.flush();
        SecurityProperties withoutPassword = new SecurityProperties(properties.jwt(), properties.refreshTokenTtl(),
                properties.lockout(), properties.corsAllowedOrigins(),
                new SecurityProperties.SuperAdmin("super_user", "super_user@example.com", ""));
        SuperAdminSeeder unconfigured =
                new SuperAdminSeeder(userRepository, refreshTokenRepository, passwordEncoder, withoutPassword);
        assertThatThrownBy(() -> unconfigured.run(null)).hasMessageContaining("SUPER_ADMIN_PASSWORD");
        assertThat(userRepository.existsByRole(Role.SUPER_ADMIN)).isFalse();
    }
}
