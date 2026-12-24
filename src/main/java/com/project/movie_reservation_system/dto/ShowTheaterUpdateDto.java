package com.project.movie_reservation_system.dto;

import jakarta.validation.constraints.NotNull;

public record ShowTheaterUpdateDto(@NotNull Long theaterId) {
}
