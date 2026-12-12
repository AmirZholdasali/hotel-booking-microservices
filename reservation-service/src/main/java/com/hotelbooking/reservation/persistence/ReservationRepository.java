package com.hotelbooking.reservation.persistence;

import com.hotelbooking.reservation.domain.Reservation;
import com.hotelbooking.reservation.domain.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

public interface ReservationRepository extends JpaRepository<Reservation, UUID>, JpaSpecificationExecutor<Reservation> {

    @Override
    @EntityGraph(attributePaths = "room")
    Page<Reservation> findAll(Specification<Reservation> spec, Pageable pageable);

    @Query("""
            select case when count(r) > 0 then true else false end
            from Reservation r
            where r.room.id = :roomId
              and r.status in :statuses
              and r.dates.checkIn < :checkOut
              and r.dates.checkOut > :checkIn
            """)
    boolean existsOverlapping(
            @Param("roomId") UUID roomId,
            @Param("statuses") Set<ReservationStatus> statuses,
            @Param("checkIn") LocalDate checkIn,
            @Param("checkOut") LocalDate checkOut
    );
}