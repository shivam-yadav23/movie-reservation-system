package com.project.movie_reservation_system.repository;

import com.project.movie_reservation_system.entity.User;
import com.project.movie_reservation_system.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByRole(Role role);

    @Modifying
    @Query(nativeQuery = true, value = """
            UPDATE users SET
                failed_login_attempts = CASE WHEN locked_until <= :now THEN 1 ELSE failed_login_attempts + 1 END,
                locked_until = CASE
                    WHEN locked_until <= :now THEN NULL
                    WHEN failed_login_attempts + 1 >= :maxAttempts THEN CAST(:lockUntil AS timestamptz)
                    ELSE locked_until END
            WHERE lower(username) = lower(:username)
            """)
    void recordFailedLogin(String username, int maxAttempts, Instant now, Instant lockUntil);

    @Modifying
    @Query("update User u set u.failedLoginAttempts = 0, u.lockedUntil = null where u.id = :userId")
    void clearFailedLogins(long userId);
}
