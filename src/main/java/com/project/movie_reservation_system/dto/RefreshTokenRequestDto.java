package com.project.movie_reservation_system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RefreshTokenRequestDto(@NotBlank @Size(max = 255) String refreshToken) {
    @Override
    public String toString() {
        return "RefreshTokenRequestDto[hidden]";
    }
}
