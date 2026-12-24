package com.project.movie_reservation_system.dto;

import com.project.movie_reservation_system.enums.MovieGenre;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record MovieRequestDto(
        @NotBlank @Size(max = 255) String movieName,
        @NotEmpty @Size(max = 8) List<@NotNull MovieGenre> genre,
        @Positive @Max(1000) int movieLength,
        @NotBlank @Size(max = 255) String movieLanguage,
        @NotNull LocalDate releaseDate
) {
}
