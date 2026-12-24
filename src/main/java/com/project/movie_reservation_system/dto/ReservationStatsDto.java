package com.project.movie_reservation_system.dto;

import java.math.BigDecimal;

public record ReservationStatsDto(
        long bookedReservations, long canceledReservations, BigDecimal revenue, BigDecimal canceledAmount
) {
}
