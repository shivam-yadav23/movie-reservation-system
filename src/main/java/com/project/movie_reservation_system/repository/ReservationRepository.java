package com.project.movie_reservation_system.repository;

import com.project.movie_reservation_system.entity.Reservation;
import com.project.movie_reservation_system.enums.ReservationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReservationRepository
        extends JpaRepository<Reservation, Long>, JpaSpecificationExecutor<Reservation> {

    Page<Reservation> findByUserId(long userId, Pageable pageable);

    boolean existsByShowId(long showId);

    boolean existsByShowIdAndReservationStatus(long showId, ReservationStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Reservation r where r.id = :reservationId")
    Optional<Reservation> findByIdForUpdate(long reservationId);

    @Query("""
            select r.reservationStatus as status, count(r) as total, sum(r.amountPaid) as amount
            from Reservation r
            where (:theaterId is null or r.show.theater.id = :theaterId)
              and (:movieId is null or r.show.movie.id = :movieId)
            group by r.reservationStatus
            """)
    List<StatusTotal> totalsByStatus(Long theaterId, Long movieId);

    interface StatusTotal {
        ReservationStatus getStatus();

        long getTotal();

        BigDecimal getAmount();
    }
}
