package com.project.movie_reservation_system.dto;

import com.project.movie_reservation_system.entity.Reservation;
import com.project.movie_reservation_system.enums.ReservationStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ReservationResponseDto(
        long id, UserSummary user, ShowResponseDto show, List<SeatResponseDto> seatsReserved,
        BigDecimal amountPaid, ReservationStatus reservationStatus, LocalDateTime createdAt
) {
    public record UserSummary(long id, String username) {
    }

    public static ReservationResponseDto from(Reservation reservation) {
        return new ReservationResponseDto(
                reservation.getId(),
                new UserSummary(reservation.getUser().getId(), reservation.getUser().getUsername()),
                ShowResponseDto.withoutSeats(reservation.getShow()),
                reservation.getSeatsReserved().stream().map(SeatResponseDto::from).toList(),
                reservation.getAmountPaid(),
                reservation.getReservationStatus(),
                reservation.getCreatedAt());
    }
}
