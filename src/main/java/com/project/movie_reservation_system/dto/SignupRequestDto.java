package com.project.movie_reservation_system.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequestDto(
        @NotBlank @Size(max = 100) String firstName,
        @Size(max = 100) String lastName,
        @NotBlank @Pattern(regexp = "[A-Za-z0-9._-]{3,50}",
                message = "must be 3-50 letters, digits, dots, dashes or underscores") String username,
        @NotBlank @Email @Size(max = 255) String email,
        @StrongPassword String password
) {
    @Override
    public String toString() {
        return "SignupRequestDto[username=" + username + "]";
    }
}
