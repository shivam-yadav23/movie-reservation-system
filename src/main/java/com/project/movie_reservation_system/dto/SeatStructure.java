package com.project.movie_reservation_system.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record SeatStructure(
        @Positive @Max(1000) int seatCount,
        @NotNull @PositiveOrZero @Digits(integer = 6, fraction = 2) BigDecimal seatPrice,
        @NotBlank @Size(max = 255) String area
) {
}
