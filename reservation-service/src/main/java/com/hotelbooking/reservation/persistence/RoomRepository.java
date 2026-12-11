package com.hotelbooking.reservation.persistence;

import com.hotelbooking.reservation.domain.Room;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.Optional;
import java.util.UUID;

public interface RoomRepository
        extends JpaRepository<Room, UUID>, JpaSpecificationExecutor<Room> {

    @Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
    @Query("select r from Room r where r.id = :roomId")
    Optional<Room> findForBooking(@Param("roomId") UUID roomId);
}