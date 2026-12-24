package com.project.movie_reservation_system.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public record ShowRequestDto(
        @NotNull Long movieId,
        @NotNull Long theaterId,
        @NotNull LocalDateTime startTime,
        @NotNull LocalDateTime endTime,
        @NotEmpty @Size(max = 20) List<@NotNull @Valid SeatStructure> seats
) {
    @AssertTrue(message = "each seat area may appear only once")
    public boolean isSeatAreasUnique() {
        return seats == null
                || seats.stream().filter(Objects::nonNull).map(SeatStructure::area).distinct().count()
                == seats.stream().filter(Objects::nonNull).count();
    }
}
