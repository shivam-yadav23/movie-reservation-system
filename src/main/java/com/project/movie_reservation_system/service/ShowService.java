package com.project.movie_reservation_system.service;

import com.project.movie_reservation_system.dto.SeatStructure;
import com.project.movie_reservation_system.dto.ShowRequestDto;
import com.project.movie_reservation_system.dto.ShowResponseDto;
import com.project.movie_reservation_system.entity.Movie;
import com.project.movie_reservation_system.entity.Seat;
import com.project.movie_reservation_system.entity.Show;
import com.project.movie_reservation_system.entity.Theater;
import com.project.movie_reservation_system.enums.ReservationStatus;
import com.project.movie_reservation_system.enums.SeatStatus;
import com.project.movie_reservation_system.exception.InvalidShowTimeException;
import com.project.movie_reservation_system.exception.MovieNotFoundException;
import com.project.movie_reservation_system.exception.OperationNotAllowedException;
import com.project.movie_reservation_system.exception.ShowNotFoundException;
import com.project.movie_reservation_system.exception.TheaterNotFoundException;
import com.project.movie_reservation_system.repository.MovieRepository;
import com.project.movie_reservation_system.repository.ReservationRepository;
import com.project.movie_reservation_system.repository.SeatRepository;
import com.project.movie_reservation_system.repository.ShowRepository;
import com.project.movie_reservation_system.repository.TheaterRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static com.project.movie_reservation_system.constant.ExceptionMessages.MOVIE_NOT_FOUND;
import static com.project.movie_reservation_system.constant.ExceptionMessages.SHOW_HAS_RESERVATIONS;
import static com.project.movie_reservation_system.constant.ExceptionMessages.SHOW_NOT_FOUND;
import static com.project.movie_reservation_system.constant.ExceptionMessages.SHOW_OVERLAPS;
import static com.project.movie_reservation_system.constant.ExceptionMessages.SHOW_TIME_INVALID;
import static com.project.movie_reservation_system.constant.ExceptionMessages.THEATER_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class ShowService {

    private static final long NEW_SHOW = 0;

    private final ShowRepository showRepository;
    private final MovieRepository movieRepository;
    private final TheaterRepository theaterRepository;
    private final SeatRepository seatRepository;
    private final ReservationRepository reservationRepository;
    private final Clock clock;

    @Transactional
    public ShowResponseDto createNewShow(ShowRequestDto request) {
        requireValidTimes(request.startTime(), request.endTime());
        Movie movie = findMovie(request.movieId());
        Theater theater = lockTheater(request.theaterId());
        requireFreeSlot(theater, NEW_SHOW, request.startTime(), request.endTime());
        Show show = showRepository.save(Show.builder()
                .movie(movie)
                .theater(theater)
                .startTime(request.startTime())
                .endTime(request.endTime())
                .build());
        List<Seat> seats = request.seats().stream()
                .flatMap(structure -> createSeats(show, structure).stream())
                .toList();
        return ShowResponseDto.withSeats(show, seatRepository.saveAll(seats));
    }

    @Transactional(readOnly = true)
    public Page<ShowResponseDto> filterShows(Long theaterId, Long movieId, LocalDate showDate, int page, int size) {
        return showRepository.findAll((root, query, builder) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (theaterId != null) {
                conditions.add(builder.equal(root.get("theater").get("id"), theaterId));
            }
            if (movieId != null) {
                conditions.add(builder.equal(root.get("movie").get("id"), movieId));
            }
            if (showDate != null) {
                conditions.add(builder.greaterThanOrEqualTo(root.get("startTime"), showDate.atStartOfDay()));
                conditions.add(builder.lessThan(root.get("startTime"), showDate.plusDays(1).atStartOfDay()));
            }
            return builder.and(conditions.toArray(Predicate[]::new));
        }, PageRequest.of(page, size, Sort.by("startTime", "id"))).map(ShowResponseDto::withoutSeats);
    }

    @Transactional(readOnly = true)
    public ShowResponseDto getShowById(long showId) {
        return showRepository.findById(showId).map(this::withSeats).orElseThrow(ShowService::showNotFound);
    }

    @Transactional
    public ShowResponseDto updateMovie(long showId, long movieId) {
        Show show = lockShowWithoutBookings(showId);
        show.setMovie(findMovie(movieId));
        return withSeats(show);
    }

    @Transactional
    public ShowResponseDto updateTheater(long showId, long theaterId) {
        Show show = lockShowWithoutBookings(showId);
        Theater theater = lockTheater(theaterId);
        requireFreeSlot(theater, showId, show.getStartTime(), show.getEndTime());
        show.setTheater(theater);
        return withSeats(show);
    }

    @Transactional
    public ShowResponseDto updateTimings(long showId, LocalDateTime startTime, LocalDateTime endTime) {
        requireValidTimes(startTime, endTime);
        Show show = lockShowWithoutBookings(showId);
        if (show.getTheater() != null) {
            requireFreeSlot(lockTheater(show.getTheater().getId()), showId, startTime, endTime);
        }
        show.setStartTime(startTime);
        show.setEndTime(endTime);
        return withSeats(show);
    }

    @Transactional
    public void deleteShowById(long showId) {
        Show show = lockShow(showId);
        if (reservationRepository.existsByShowId(showId)) {
            throw new OperationNotAllowedException(SHOW_HAS_RESERVATIONS, HttpStatus.CONFLICT);
        }
        seatRepository.deleteByShowId(showId);
        showRepository.delete(show);
    }

    private ShowResponseDto withSeats(Show show) {
        return ShowResponseDto.withSeats(show, seatRepository.findByShowIdOrderById(show.getId()));
    }

    private Show lockShowWithoutBookings(long showId) {
        Show show = lockShow(showId);
        if (reservationRepository.existsByShowIdAndReservationStatus(showId, ReservationStatus.BOOKED)) {
            throw new OperationNotAllowedException(SHOW_HAS_RESERVATIONS, HttpStatus.CONFLICT);
        }
        return show;
    }

    private Show lockShow(long showId) {
        return showRepository.findByIdForUpdate(showId).orElseThrow(ShowService::showNotFound);
    }

    private Movie findMovie(long movieId) {
        return movieRepository.findById(movieId)
                .orElseThrow(() -> new MovieNotFoundException(MOVIE_NOT_FOUND, HttpStatus.BAD_REQUEST));
    }

    private Theater lockTheater(long theaterId) {
        return theaterRepository.findByIdForUpdate(theaterId)
                .orElseThrow(() -> new TheaterNotFoundException(THEATER_NOT_FOUND, HttpStatus.BAD_REQUEST));
    }

    private void requireFreeSlot(Theater theater, long showId, LocalDateTime startTime, LocalDateTime endTime) {
        if (showRepository.existsOverlapping(theater.getId(), showId, startTime, endTime)) {
            throw new OperationNotAllowedException(SHOW_OVERLAPS, HttpStatus.CONFLICT);
        }
    }

    private void requireValidTimes(LocalDateTime startTime, LocalDateTime endTime) {
        if (!endTime.isAfter(startTime) || !startTime.isAfter(LocalDateTime.now(clock))) {
            throw new InvalidShowTimeException(SHOW_TIME_INVALID, HttpStatus.BAD_REQUEST);
        }
    }

    private static List<Seat> createSeats(Show show, SeatStructure structure) {
        return IntStream.rangeClosed(1, structure.seatCount())
                .mapToObj(number -> Seat.builder()
                        .show(show)
                        .status(SeatStatus.UNBOOKED)
                        .price(structure.seatPrice())
                        .number(number)
                        .area(structure.area())
                        .build())
                .toList();
    }

    private static ShowNotFoundException showNotFound() {
        return new ShowNotFoundException(SHOW_NOT_FOUND, HttpStatus.NOT_FOUND);
    }
}
