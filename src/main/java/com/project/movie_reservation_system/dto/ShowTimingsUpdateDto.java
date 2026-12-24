package com.project.movie_reservation_system.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record ShowTimingsUpdateDto(@NotNull LocalDateTime startTime, @NotNull LocalDateTime endTime) {
}
