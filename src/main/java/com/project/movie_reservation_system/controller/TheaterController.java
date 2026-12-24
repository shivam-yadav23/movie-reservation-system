package com.project.movie_reservation_system.controller;

import com.project.movie_reservation_system.dto.ApiResponseDto;
import com.project.movie_reservation_system.dto.PagedApiResponseDto;
import com.project.movie_reservation_system.dto.TheaterRequestDto;
import com.project.movie_reservation_system.dto.TheaterResponseDto;
import com.project.movie_reservation_system.security.AdminOnly;
import com.project.movie_reservation_system.service.TheaterService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/theaters")
@RequiredArgsConstructor
public class TheaterController {

    private final TheaterService theaterService;

    @GetMapping("/all")
    public ResponseEntity<PagedApiResponseDto> getAllTheaters(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(PagedApiResponseDto.from(theaterService.getAllTheaters(page, size)));
    }

    @GetMapping("/location/{location}")
    public ResponseEntity<PagedApiResponseDto> getAllTheatersByLocation(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
            @PathVariable String location
    ) {
        return ResponseEntity.ok(PagedApiResponseDto.from(
                theaterService.getAllTheatersByLocation(page, size, location)));
    }

    @GetMapping("/theater/{theaterId}")
    public ResponseEntity<ApiResponseDto> getTheaterById(@PathVariable long theaterId) {
        return ResponseEntity.ok(ApiResponseDto.builder()
                .message("Fetched theater by id: " + theaterId)
                .data(theaterService.getTheaterById(theaterId))
                .build());
    }

    @AdminOnly
    @PostMapping("/theater/create")
    public ResponseEntity<ApiResponseDto> createTheater(@Valid @RequestBody TheaterRequestDto request) {
        TheaterResponseDto theater = theaterService.createNewTheater(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponseDto.builder()
                .message("New Theater created with id: " + theater.id())
                .data(theater)
                .build());
    }

    @AdminOnly
    @PutMapping("/theater/update/{theaterId}")
    public ResponseEntity<ApiResponseDto> updateTheaterById(@PathVariable long theaterId,
                                                            @Valid @RequestBody TheaterRequestDto request) {
        return ResponseEntity.ok(ApiResponseDto.builder()
                .message("Theater updated")
                .data(theaterService.updateTheaterById(theaterId, request))
                .build());
    }

    @AdminOnly
    @DeleteMapping("/theater/delete/{theaterId}")
    public ResponseEntity<Void> deleteTheaterById(@PathVariable long theaterId) {
        theaterService.deleteTheaterById(theaterId);
        return ResponseEntity.noContent().build();
    }
}
