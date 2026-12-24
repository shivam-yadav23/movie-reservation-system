package com.project.movie_reservation_system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AuthRequestDto(
        @NotBlank @Size(max = 255) String username,
        @NotBlank @Size(max = 255) String password
) {
    @Override
    public String toString() {
        return "AuthRequestDto[username=" + username + "]";
    }
}
