package com.project.movie_reservation_system.repository;

import com.project.movie_reservation_system.entity.Show;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface ShowRepository extends JpaRepository<Show, Long>, JpaSpecificationExecutor<Show> {

    boolean existsByMovieId(long movieId);

    boolean existsByTheaterId(long theaterId);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select s from Show s where s.id = :showId")
    Optional<Show> findByIdForBooking(long showId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Show s where s.id = :showId")
    Optional<Show> findByIdForUpdate(long showId);

    @Query("""
            select count(s) > 0 from Show s
            where s.theater.id = :theaterId and s.id <> :ignoredShowId
              and s.startTime < :endTime and s.endTime > :startTime
            """)
    boolean existsOverlapping(long theaterId, long ignoredShowId, LocalDateTime startTime, LocalDateTime endTime);
}
