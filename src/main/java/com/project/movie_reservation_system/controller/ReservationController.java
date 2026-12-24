package com.project.movie_reservation_system.controller;

import com.project.movie_reservation_system.dto.ApiResponseDto;
import com.project.movie_reservation_system.dto.PagedApiResponseDto;
import com.project.movie_reservation_system.dto.ReservationRequestDto;
import com.project.movie_reservation_system.dto.ReservationResponseDto;
import com.project.movie_reservation_system.dto.ReservationStatsDto;
import com.project.movie_reservation_system.enums.ReservationStatus;
import com.project.movie_reservation_system.security.AdminOnly;
import com.project.movie_reservation_system.security.CurrentUser;
import com.project.movie_reservation_system.service.ReservationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    @GetMapping("/user/all")
    public ResponseEntity<PagedApiResponseDto> getAllReservationsForCurrentUser(
            @AuthenticationPrincipal CurrentUser currentUser,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(PagedApiResponseDto.from(
                reservationService.getReservationsOf(currentUser, page, size)));
    }

    @AdminOnly
    @GetMapping("/filter")
    public ResponseEntity<PagedApiResponseDto> filterReservations(
            @RequestParam(required = false) Long theaterId,
            @RequestParam(required = false) Long movieId,
            @RequestParam(required = false) Long userId,
            @RequestParam(defaultValue = "BOOKED") ReservationStatus reservationStatus,
            @RequestParam(required = false) LocalDate createdDate,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(PagedApiResponseDto.from(reservationService.filterReservations(
                theaterId, movieId, userId, reservationStatus, createdDate, page, size)));
    }

    @AdminOnly
    @GetMapping("/stats")
    public ResponseEntity<ReservationStatsDto> getStats(
            @RequestParam(required = false) Long theaterId,
            @RequestParam(required = false) Long movieId
    ) {
        return ResponseEntity.ok(reservationService.getStats(theaterId, movieId));
    }

    @PostMapping("/reserve")
    public ResponseEntity<ApiResponseDto> createReservation(@AuthenticationPrincipal CurrentUser currentUser,
                                                            @Valid @RequestBody ReservationRequestDto request) {
        ReservationResponseDto reservation = reservationService.createReservation(request, currentUser);
        return respond(HttpStatus.CREATED, "Reservation created with id: " + reservation.id(), reservation);
    }

    @GetMapping("/reservation/{reservationId}")
    public ResponseEntity<ApiResponseDto> getReservationById(@AuthenticationPrincipal CurrentUser currentUser,
                                                             @PathVariable long reservationId) {
        return respond(HttpStatus.OK, "Reservation Fetched with id: " + reservationId,
                reservationService.getReservationById(reservationId, currentUser));
    }

    @PostMapping("/cancel/{reservationId}")
    public ResponseEntity<ApiResponseDto> cancelReservation(@AuthenticationPrincipal CurrentUser currentUser,
                                                            @PathVariable long reservationId) {
        return respond(HttpStatus.OK, "Reservation Canceled",
                reservationService.cancelReservation(reservationId, currentUser));
    }

    private static ResponseEntity<ApiResponseDto> respond(HttpStatus status, String message,
                                                          ReservationResponseDto reservation) {
        return ResponseEntity.status(status).body(ApiResponseDto.builder().message(message).data(reservation).build());
    }
}
