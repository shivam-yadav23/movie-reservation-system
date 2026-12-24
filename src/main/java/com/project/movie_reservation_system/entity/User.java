package com.project.movie_reservation_system.entity;

import com.project.movie_reservation_system.enums.Role;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@DynamicUpdate
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private long id;

    private String firstName;
    private String lastName;
    private String username;
    private String email;

    @Enumerated(EnumType.STRING)
    private Role role;

    private String password;

    @Builder.Default
    private boolean enabled = true;

    private int failedLoginAttempts;

    private Instant lockedUntil;

    private int tokenVersion;

    public void invalidateTokens() {
        tokenVersion++;
    }
}
