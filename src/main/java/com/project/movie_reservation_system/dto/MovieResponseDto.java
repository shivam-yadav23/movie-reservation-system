package com.project.movie_reservation_system.dto;

import com.project.movie_reservation_system.entity.Movie;
import com.project.movie_reservation_system.enums.MovieGenre;

import java.time.LocalDate;
import java.util.List;

public record MovieResponseDto(
        long id, String movieName, List<MovieGenre> genre, int movieLength, String movieLanguage, LocalDate releaseDate
) {
    public static MovieResponseDto from(Movie movie) {
        return new MovieResponseDto(movie.getId(), movie.getMovieName(), movie.getGenre(),
                movie.getMovieLength(), movie.getMovieLanguage(), movie.getReleaseDate());
    }
}
