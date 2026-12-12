package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.persistence.entity.Room;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {

    @Override
    @EntityGraph(attributePaths = {"location", "equipment"})
    List<Room> findAll();

    @Override
    @EntityGraph(attributePaths = {"location", "equipment"})
    Optional<Room> findById(Long id);

    @EntityGraph(attributePaths = {"location", "equipment"})
    List<Room> findByLocationId(Long locationId);

    boolean existsByLocationId(Long locationId);
    boolean existsByLocationIdAndName(Long locationId, String name);
    boolean existsByLocationIdAndNameAndIdNot(Long locationId, String name, Long id);
    boolean existsByEquipmentId(Long equipmentId);

    /** Bloquea la fila de la sala para serializar las reservas concurrentes (RN-01). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Room r join fetch r.location where r.id = :id")
    Optional<Room> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"location", "equipment"})
    @Query("""
            select r from Room r
            where r.location.id = :locationId and r.active = true
              and not exists (select b.id from Booking b
                              where b.room = r and b.status in :statuses
                                and b.startTime < :end and b.endTime > :start)
            """)
    List<Room> findFreeRooms(@Param("locationId") Long locationId,
                             @Param("start") LocalDateTime start,
                             @Param("end") LocalDateTime end,
                             @Param("statuses") Collection<BookingStatus> statuses);
}
