package com.project.movie_reservation_system.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.UniqueElements;

import java.math.BigDecimal;
import java.util.List;

public record ReservationRequestDto(
        @NotNull Long showId,
        @NotEmpty @Size(max = 10) @UniqueElements List<@NotNull Long> seatIdsToReserve,
        @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal amount
) {
}
