package com.project.movie_reservation_system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequestDto(
        @NotBlank @Size(max = 255) String currentPassword,
        @StrongPassword String newPassword
) {
    @Override
    public String toString() {
        return "ChangePasswordRequestDto[hidden]";
    }
}
