package com.project.movie_reservation_system.dto;

import com.project.movie_reservation_system.entity.Seat;
import com.project.movie_reservation_system.entity.Show;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ShowResponseDto(
        long id, MovieResponseDto movie, TheaterResponseDto theater,
        LocalDateTime startTime, LocalDateTime endTime, List<SeatResponseDto> seats
) {
    public static ShowResponseDto withoutSeats(Show show) {
        return new ShowResponseDto(show.getId(), MovieResponseDto.from(show.getMovie()),
                TheaterResponseDto.from(show.getTheater()), show.getStartTime(), show.getEndTime(), null);
    }

    public static ShowResponseDto withSeats(Show show, List<Seat> seats) {
        return new ShowResponseDto(show.getId(), MovieResponseDto.from(show.getMovie()),
                TheaterResponseDto.from(show.getTheater()), show.getStartTime(), show.getEndTime(),
                seats.stream().map(SeatResponseDto::from).toList());
    }
}
