package com.project.movie_reservation_system.dto;

import com.project.movie_reservation_system.entity.Seat;
import com.project.movie_reservation_system.enums.SeatStatus;

import java.math.BigDecimal;

public record SeatResponseDto(long id, SeatStatus status, BigDecimal price, int number, String area) {
    public static SeatResponseDto from(Seat seat) {
        return new SeatResponseDto(seat.getId(), seat.getStatus(), seat.getPrice(), seat.getNumber(), seat.getArea());
    }
}
