package com.project.movie_reservation_system.controller;

import com.project.movie_reservation_system.dto.ApiResponseDto;
import com.project.movie_reservation_system.dto.PagedApiResponseDto;
import com.project.movie_reservation_system.dto.ShowMovieUpdateDto;
import com.project.movie_reservation_system.dto.ShowRequestDto;
import com.project.movie_reservation_system.dto.ShowResponseDto;
import com.project.movie_reservation_system.dto.ShowTheaterUpdateDto;
import com.project.movie_reservation_system.dto.ShowTimingsUpdateDto;
import com.project.movie_reservation_system.security.AdminOnly;
import com.project.movie_reservation_system.service.ShowService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/shows")
@RequiredArgsConstructor
public class ShowController {

    private final ShowService showService;

    @GetMapping("/all")
    public ResponseEntity<PagedApiResponseDto> getAllShows(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(PagedApiResponseDto.from(showService.filterShows(null, null, null, page, size)));
    }

    @GetMapping("/filter")
    public ResponseEntity<PagedApiResponseDto> filterShows(
            @RequestParam(required = false) Long theaterId,
            @RequestParam(required = false) Long movieId,
            @RequestParam(required = false) LocalDate showDate,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(PagedApiResponseDto.from(
                showService.filterShows(theaterId, movieId, showDate, page, size)));
    }

    @GetMapping("/show/{showId}")
    public ResponseEntity<ApiResponseDto> getShowById(@PathVariable long showId) {
        return respond(HttpStatus.OK, "Fetched show with id: " + showId, showService.getShowById(showId));
    }

    @AdminOnly
    @PostMapping("/show/create")
    public ResponseEntity<ApiResponseDto> createShow(@Valid @RequestBody ShowRequestDto request) {
        ShowResponseDto show = showService.createNewShow(request);
        return respond(HttpStatus.CREATED, "Show created with id: " + show.id(), show);
    }

    @AdminOnly
    @PatchMapping("/show/update/movie/{showId}")
    public ResponseEntity<ApiResponseDto> updateMovie(@PathVariable long showId,
                                                      @Valid @RequestBody ShowMovieUpdateDto request) {
        return respond(HttpStatus.OK, "Show movie updated", showService.updateMovie(showId, request.movieId()));
    }

    @AdminOnly
    @PatchMapping("/show/update/theatre/{showId}")
    public ResponseEntity<ApiResponseDto> updateTheatre(@PathVariable long showId,
                                                        @Valid @RequestBody ShowTheaterUpdateDto request) {
        return respond(HttpStatus.OK, "Show theater updated", showService.updateTheater(showId, request.theaterId()));
    }

    @AdminOnly
    @PatchMapping("/show/update/timings/{showId}")
    public ResponseEntity<ApiResponseDto> updateShowTimings(@PathVariable long showId,
                                                            @Valid @RequestBody ShowTimingsUpdateDto request) {
        return respond(HttpStatus.OK, "Show timings updated",
                showService.updateTimings(showId, request.startTime(), request.endTime()));
    }

    @AdminOnly
    @DeleteMapping("/show/delete/{showId}")
    public ResponseEntity<Void> deleteShowById(@PathVariable long showId) {
        showService.deleteShowById(showId);
        return ResponseEntity.noContent().build();
    }

    private static ResponseEntity<ApiResponseDto> respond(HttpStatus status, String message, ShowResponseDto show) {
        return ResponseEntity.status(status).body(ApiResponseDto.builder().message(message).data(show).build());
    }
}
