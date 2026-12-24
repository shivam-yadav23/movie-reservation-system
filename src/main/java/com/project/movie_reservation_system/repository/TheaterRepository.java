package com.project.movie_reservation_system.repository;

import com.project.movie_reservation_system.entity.Theater;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TheaterRepository extends JpaRepository<Theater, Long> {

    Page<Theater> findAllByLocationIgnoreCase(String location, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Theater t where t.id = :theaterId")
    Optional<Theater> findByIdForUpdate(long theaterId);
}
