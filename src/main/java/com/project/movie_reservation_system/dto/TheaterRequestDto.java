package com.project.movie_reservation_system.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TheaterRequestDto(
        @NotBlank @Size(max = 255) String name,
        @NotBlank @Size(max = 255) String location
) {
}
