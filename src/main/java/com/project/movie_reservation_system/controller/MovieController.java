package com.project.movie_reservation_system.controller;

import com.project.movie_reservation_system.dto.ApiResponseDto;
import com.project.movie_reservation_system.dto.MovieRequestDto;
import com.project.movie_reservation_system.dto.PagedApiResponseDto;
import com.project.movie_reservation_system.enums.MovieGenre;
import com.project.movie_reservation_system.security.AdminOnly;
import com.project.movie_reservation_system.service.MovieService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/movies")
@RequiredArgsConstructor
public class MovieController {

    private final MovieService movieService;

    @GetMapping("/all")
    public ResponseEntity<PagedApiResponseDto> getAllMovies(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int pageSize
    ) {
        return ResponseEntity.ok(PagedApiResponseDto.from(
                movieService.filterMovies(null, null, null, page, pageSize)));
    }

    @GetMapping("/filter")
    public ResponseEntity<PagedApiResponseDto> filterMovies(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) MovieGenre genre,
            @RequestParam(required = false) String language,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(PagedApiResponseDto.from(movieService.filterMovies(name, genre, language, page, size)));
    }

    @GetMapping("/movie/{movieId}")
    public ResponseEntity<ApiResponseDto> getMovieById(@PathVariable long movieId) {
        return ResponseEntity.ok(ApiResponseDto.builder()
                .message("Fetched movie with id: " + movieId)
                .data(movieService.getMovieById(movieId))
                .build());
    }

    @AdminOnly
    @PostMapping("/create")
    public ResponseEntity<ApiResponseDto> createNewMovie(@Valid @RequestBody MovieRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponseDto.builder()
                .message("Movie created")
                .data(movieService.createNewMovie(request))
                .build());
    }

    @AdminOnly
    @PutMapping("/movie/update/{movieId}")
    public ResponseEntity<ApiResponseDto> updateMovieById(@PathVariable long movieId,
                                                          @Valid @RequestBody MovieRequestDto request) {
        return ResponseEntity.ok(ApiResponseDto.builder()
                .message("Movie updated")
                .data(movieService.updateMovieById(movieId, request))
                .build());
    }

    @AdminOnly
    @DeleteMapping("/movie/delete/{movieId}")
    public ResponseEntity<Void> deleteMovieById(@PathVariable long movieId) {
        movieService.deleteMovieById(movieId);
        return ResponseEntity.noContent().build();
    }
}
