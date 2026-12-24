package com.project.movie_reservation_system.dto;

import com.project.movie_reservation_system.entity.User;
import com.project.movie_reservation_system.enums.Role;

public record UserResponseDto(
        long id, String firstName, String lastName, String username, String email, Role role, boolean enabled
) {
    public static UserResponseDto from(User user) {
        return new UserResponseDto(user.getId(), user.getFirstName(), user.getLastName(),
                user.getUsername(), user.getEmail(), user.getRole(), user.isEnabled());
    }
}
