package com.project.movie_reservation_system.service;

import com.project.movie_reservation_system.dto.MovieRequestDto;
import com.project.movie_reservation_system.dto.MovieResponseDto;
import com.project.movie_reservation_system.entity.Movie;
import com.project.movie_reservation_system.enums.MovieGenre;
import com.project.movie_reservation_system.exception.MovieNotFoundException;
import com.project.movie_reservation_system.exception.OperationNotAllowedException;
import com.project.movie_reservation_system.repository.MovieRepository;
import com.project.movie_reservation_system.repository.ShowRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.hibernate.query.criteria.HibernateCriteriaBuilder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.project.movie_reservation_system.constant.ExceptionMessages.MOVIE_HAS_SHOWS;
import static com.project.movie_reservation_system.constant.ExceptionMessages.MOVIE_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class MovieService {

    private final MovieRepository movieRepository;
    private final ShowRepository showRepository;

    @Transactional(readOnly = true)
    public Page<MovieResponseDto> filterMovies(String name, MovieGenre genre, String language, int page, int size) {
        return movieRepository.findAll((root, query, builder) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (StringUtils.hasText(name)) {
                conditions.add(builder.like(builder.lower(root.get("movieName")), containsPattern(name), '\\'));
            }
            if (genre != null) {
                HibernateCriteriaBuilder hibernateBuilder = (HibernateCriteriaBuilder) builder;
                conditions.add(hibernateBuilder.collectionIncludes(root.<List<MovieGenre>>get("genre"), List.of(genre)));
            }
            if (StringUtils.hasText(language)) {
                conditions.add(builder.equal(
                        builder.lower(root.get("movieLanguage")), language.trim().toLowerCase(Locale.ROOT)));
            }
            return builder.and(conditions.toArray(Predicate[]::new));
        }, PageRequest.of(page, size, Sort.by("id"))).map(MovieResponseDto::from);
    }

    @Transactional(readOnly = true)
    public MovieResponseDto getMovieById(long movieId) {
        return MovieResponseDto.from(find(movieId));
    }

    @Transactional
    public MovieResponseDto createNewMovie(MovieRequestDto request) {
        Movie movie = new Movie();
        apply(request, movie);
        return MovieResponseDto.from(movieRepository.save(movie));
    }

    @Transactional
    public MovieResponseDto updateMovieById(long movieId, MovieRequestDto request) {
        Movie movie = find(movieId);
        apply(request, movie);
        return MovieResponseDto.from(movie);
    }

    @Transactional
    public void deleteMovieById(long movieId) {
        Movie movie = find(movieId);
        if (showRepository.existsByMovieId(movieId)) {
            throw new OperationNotAllowedException(MOVIE_HAS_SHOWS, HttpStatus.CONFLICT);
        }
        movieRepository.delete(movie);
    }

    private Movie find(long movieId) {
        return movieRepository.findById(movieId)
                .orElseThrow(() -> new MovieNotFoundException(MOVIE_NOT_FOUND, HttpStatus.NOT_FOUND));
    }

    private static void apply(MovieRequestDto request, Movie movie) {
        movie.setMovieName(request.movieName());
        movie.setGenre(new ArrayList<>(request.genre()));
        movie.setMovieLanguage(request.movieLanguage());
        movie.setMovieLength(request.movieLength());
        movie.setReleaseDate(request.releaseDate());
    }

    private static String containsPattern(String text) {
        String escaped = text.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
