package com.project.movie_reservation_system.security;

import com.project.movie_reservation_system.entity.User;
import com.project.movie_reservation_system.enums.Role;
import org.springframework.security.core.AuthenticatedPrincipal;

public record CurrentUser(long id, String username, Role role) implements AuthenticatedPrincipal {

    public static CurrentUser from(User user) {
        return new CurrentUser(user.getId(), user.getUsername(), user.getRole());
    }

    public boolean isAdmin() {
        return role == Role.ADMIN || role == Role.SUPER_ADMIN;
    }

    @Override
    public String getName() {
        return username;
    }
}
