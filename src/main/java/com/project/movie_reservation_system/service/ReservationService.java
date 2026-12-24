package com.project.movie_reservation_system.service;

import com.project.movie_reservation_system.dto.ReservationRequestDto;
import com.project.movie_reservation_system.dto.ReservationResponseDto;
import com.project.movie_reservation_system.dto.ReservationStatsDto;
import com.project.movie_reservation_system.entity.Reservation;
import com.project.movie_reservation_system.entity.Seat;
import com.project.movie_reservation_system.entity.Show;
import com.project.movie_reservation_system.enums.ReservationStatus;
import com.project.movie_reservation_system.enums.SeatStatus;
import com.project.movie_reservation_system.exception.AmountNotMatchException;
import com.project.movie_reservation_system.exception.OperationNotAllowedException;
import com.project.movie_reservation_system.exception.ReservationNotFoundException;
import com.project.movie_reservation_system.exception.SeatAlreadyBookedException;
import com.project.movie_reservation_system.exception.SeatLockAcquiredException;
import com.project.movie_reservation_system.exception.SeatNotFoundException;
import com.project.movie_reservation_system.exception.ShowNotFoundException;
import com.project.movie_reservation_system.exception.ShowStartedException;
import com.project.movie_reservation_system.repository.ReservationRepository;
import com.project.movie_reservation_system.repository.ReservationRepository.StatusTotal;
import com.project.movie_reservation_system.repository.SeatRepository;
import com.project.movie_reservation_system.repository.ShowRepository;
import com.project.movie_reservation_system.repository.UserRepository;
import com.project.movie_reservation_system.security.CurrentUser;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static com.project.movie_reservation_system.constant.ExceptionMessages.AMOUNT_NOT_MATCH;
import static com.project.movie_reservation_system.constant.ExceptionMessages.RESERVATION_ALREADY_CANCELED;
import static com.project.movie_reservation_system.constant.ExceptionMessages.RESERVATION_NOT_FOUND;
import static com.project.movie_reservation_system.constant.ExceptionMessages.SEAT_ALREADY_BOOKED;
import static com.project.movie_reservation_system.constant.ExceptionMessages.SEAT_LOCK_ACQUIRED;
import static com.project.movie_reservation_system.constant.ExceptionMessages.SEAT_NOT_FOUND;
import static com.project.movie_reservation_system.constant.ExceptionMessages.SHOW_NOT_FOUND;
import static com.project.movie_reservation_system.constant.ExceptionMessages.SHOW_STARTED_EXCEPTION;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "id");

    private final ReservationRepository reservationRepository;
    private final SeatRepository seatRepository;
    private final ShowRepository showRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    @Transactional
    public ReservationResponseDto createReservation(ReservationRequestDto request, CurrentUser currentUser) {
        Show show = showRepository.findByIdForBooking(request.showId())
                .orElseThrow(() -> new ShowNotFoundException(SHOW_NOT_FOUND, HttpStatus.BAD_REQUEST));
        requireNotStarted(show);

        List<Seat> seats = lockSeats(request);
        if (seats.size() != request.seatIdsToReserve().size()) {
            throw new SeatNotFoundException(SEAT_NOT_FOUND, HttpStatus.BAD_REQUEST);
        }
        if (seats.stream().anyMatch(seat -> seat.getStatus() == SeatStatus.BOOKED)) {
            throw new SeatAlreadyBookedException(SEAT_ALREADY_BOOKED, HttpStatus.CONFLICT);
        }
        BigDecimal amountToBePaid = seats.stream().map(Seat::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (request.amount().compareTo(amountToBePaid) != 0) {
            throw new AmountNotMatchException(AMOUNT_NOT_MATCH, HttpStatus.BAD_REQUEST);
        }

        seats.forEach(seat -> seat.setStatus(SeatStatus.BOOKED));
        return ReservationResponseDto.from(reservationRepository.save(Reservation.builder()
                .reservationStatus(ReservationStatus.BOOKED)
                .seatsReserved(new ArrayList<>(seats))
                .show(show)
                .user(userRepository.getReferenceById(currentUser.id()))
                .amountPaid(amountToBePaid)
                .createdAt(LocalDateTime.now(clock))
                .build()));
    }

    @Transactional(readOnly = true)
    public ReservationResponseDto getReservationById(long reservationId, CurrentUser currentUser) {
        return reservationRepository.findById(reservationId)
                .filter(reservation -> canAccess(reservation, currentUser))
                .map(ReservationResponseDto::from)
                .orElseThrow(ReservationService::notFound);
    }

    @Transactional
    public ReservationResponseDto cancelReservation(long reservationId, CurrentUser currentUser) {
        Reservation reservation = reservationRepository.findByIdForUpdate(reservationId)
                .filter(found -> canAccess(found, currentUser))
                .orElseThrow(ReservationService::notFound);
        if (reservation.getReservationStatus() == ReservationStatus.CANCELED) {
            throw new OperationNotAllowedException(RESERVATION_ALREADY_CANCELED, HttpStatus.CONFLICT);
        }
        requireNotStarted(reservation.getShow());
        reservation.getSeatsReserved().forEach(seat -> seat.setStatus(SeatStatus.UNBOOKED));
        reservation.setReservationStatus(ReservationStatus.CANCELED);
        return ReservationResponseDto.from(reservation);
    }

    @Transactional(readOnly = true)
    public Page<ReservationResponseDto> getReservationsOf(CurrentUser currentUser, int page, int size) {
        return reservationRepository.findByUserId(currentUser.id(), PageRequest.of(page, size, NEWEST_FIRST))
                .map(ReservationResponseDto::from);
    }

    @Transactional(readOnly = true)
    public Page<ReservationResponseDto> filterReservations(Long theaterId, Long movieId, Long userId,
                                                           ReservationStatus status, LocalDate createdDate,
                                                           int page, int size) {
        return reservationRepository.findAll((root, query, builder) -> {
            List<Predicate> conditions = new ArrayList<>();
            conditions.add(builder.equal(root.get("reservationStatus"), status));
            if (theaterId != null) {
                conditions.add(builder.equal(root.get("show").get("theater").get("id"), theaterId));
            }
            if (movieId != null) {
                conditions.add(builder.equal(root.get("show").get("movie").get("id"), movieId));
            }
            if (userId != null) {
                conditions.add(builder.equal(root.get("user").get("id"), userId));
            }
            if (createdDate != null) {
                conditions.add(builder.greaterThanOrEqualTo(root.get("createdAt"), createdDate.atStartOfDay()));
                conditions.add(builder.lessThan(root.get("createdAt"), createdDate.plusDays(1).atStartOfDay()));
            }
            return builder.and(conditions.toArray(Predicate[]::new));
        }, PageRequest.of(page, size, NEWEST_FIRST)).map(ReservationResponseDto::from);
    }

    @Transactional(readOnly = true)
    public ReservationStatsDto getStats(Long theaterId, Long movieId) {
        long booked = 0;
        long canceled = 0;
        BigDecimal revenue = BigDecimal.ZERO;
        BigDecimal canceledAmount = BigDecimal.ZERO;
        for (StatusTotal total : reservationRepository.totalsByStatus(theaterId, movieId)) {
            if (total.getStatus() == ReservationStatus.BOOKED) {
                booked = total.getTotal();
                revenue = total.getAmount();
            } else {
                canceled = total.getTotal();
                canceledAmount = total.getAmount();
            }
        }
        return new ReservationStatsDto(booked, canceled, revenue, canceledAmount);
    }

    private List<Seat> lockSeats(ReservationRequestDto request) {
        try {
            return seatRepository.findForBooking(request.showId(), request.seatIdsToReserve());
        } catch (PessimisticLockingFailureException exception) {
            throw new SeatLockAcquiredException(SEAT_LOCK_ACQUIRED, HttpStatus.CONFLICT);
        }
    }

    private void requireNotStarted(Show show) {
        if (!LocalDateTime.now(clock).isBefore(show.getStartTime())) {
            throw new ShowStartedException(SHOW_STARTED_EXCEPTION, HttpStatus.BAD_REQUEST);
        }
    }

    private static boolean canAccess(Reservation reservation, CurrentUser currentUser) {
        return currentUser.isAdmin() || reservation.getUser().getId() == currentUser.id();
    }

    private static ReservationNotFoundException notFound() {
        return new ReservationNotFoundException(RESERVATION_NOT_FOUND, HttpStatus.NOT_FOUND);
    }
}
