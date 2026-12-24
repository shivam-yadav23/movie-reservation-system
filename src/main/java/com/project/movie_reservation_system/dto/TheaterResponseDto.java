package com.project.movie_reservation_system.dto;

import com.project.movie_reservation_system.entity.Theater;

public record TheaterResponseDto(long id, String name, String location) {
    public static TheaterResponseDto from(Theater theater) {
        return theater == null ? null : new TheaterResponseDto(theater.getId(), theater.getName(), theater.getLocation());
    }
}
