package com.project.movie_reservation_system.service;

import com.project.movie_reservation_system.dto.TheaterRequestDto;
import com.project.movie_reservation_system.dto.TheaterResponseDto;
import com.project.movie_reservation_system.entity.Theater;
import com.project.movie_reservation_system.exception.OperationNotAllowedException;
import com.project.movie_reservation_system.exception.TheaterNotFoundException;
import com.project.movie_reservation_system.repository.ShowRepository;
import com.project.movie_reservation_system.repository.TheaterRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.project.movie_reservation_system.constant.ExceptionMessages.THEATER_HAS_SHOWS;
import static com.project.movie_reservation_system.constant.ExceptionMessages.THEATER_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class TheaterService {

    private final TheaterRepository theaterRepository;
    private final ShowRepository showRepository;

    @Transactional
    public TheaterResponseDto createNewTheater(TheaterRequestDto request) {
        return TheaterResponseDto.from(theaterRepository.save(Theater.builder()
                .name(request.name())
                .location(request.location())
                .build()));
    }

    @Transactional(readOnly = true)
    public Page<TheaterResponseDto> getAllTheaters(int page, int size) {
        return theaterRepository.findAll(PageRequest.of(page, size, Sort.by("id"))).map(TheaterResponseDto::from);
    }

    @Transactional(readOnly = true)
    public Page<TheaterResponseDto> getAllTheatersByLocation(int page, int size, String location) {
        return theaterRepository.findAllByLocationIgnoreCase(location, PageRequest.of(page, size, Sort.by("id")))
                .map(TheaterResponseDto::from);
    }

    @Transactional(readOnly = true)
    public TheaterResponseDto getTheaterById(long theaterId) {
        return TheaterResponseDto.from(find(theaterId));
    }

    @Transactional
    public TheaterResponseDto updateTheaterById(long theaterId, TheaterRequestDto request) {
        Theater theater = find(theaterId);
        theater.setName(request.name());
        theater.setLocation(request.location());
        return TheaterResponseDto.from(theater);
    }

    @Transactional
    public void deleteTheaterById(long theaterId) {
        Theater theater = find(theaterId);
        if (showRepository.existsByTheaterId(theaterId)) {
            throw new OperationNotAllowedException(THEATER_HAS_SHOWS, HttpStatus.CONFLICT);
        }
        theaterRepository.delete(theater);
    }

    private Theater find(long theaterId) {
        return theaterRepository.findById(theaterId)
                .orElseThrow(() -> new TheaterNotFoundException(THEATER_NOT_FOUND, HttpStatus.NOT_FOUND));
    }
}
