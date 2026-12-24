package com.project.movie_reservation_system.repository;

import com.project.movie_reservation_system.entity.Seat;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface SeatRepository extends JpaRepository<Seat, Long> {

    List<Seat> findByShowIdOrderById(long showId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "0"))
    @Query("select s from Seat s where s.show.id = :showId and s.id in :seatIds order by s.id")
    List<Seat> findForBooking(long showId, Collection<Long> seatIds);

    @Modifying
    @Query("delete from Seat s where s.show.id = :showId")
    void deleteByShowId(long showId);
}
