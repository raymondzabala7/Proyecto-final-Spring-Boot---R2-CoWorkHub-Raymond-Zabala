package com.coworkhub.persistence.repository;

import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    String[] DETAILS = {"room", "room.location", "member", "items", "items.service"};

    @EntityGraph(attributePaths = {"room", "room.location", "member", "items", "items.service"})
    Optional<Booking> findDetailedById(Long id);

    @Override
    @EntityGraph(attributePaths = {"room", "room.location", "member", "items", "items.service"})
    List<Booking> findAll();

    @EntityGraph(attributePaths = {"room", "room.location", "member", "items", "items.service"})
    List<Booking> findByMemberId(Long memberId);

    @EntityGraph(attributePaths = {"room", "room.location", "member", "items", "items.service"})
    List<Booking> findByStatus(BookingStatus status);

    @EntityGraph(attributePaths = {"room", "room.location", "member", "items", "items.service"})
    List<Booking> findByRoomIdAndStartTimeGreaterThanEqualAndStartTimeLessThan(Long roomId, LocalDateTime from, LocalDateTime to);

    List<Booking> findByMemberIdAndStatusInAndStartTimeGreaterThanEqualAndStartTimeLessThan(
            Long memberId, Collection<BookingStatus> statuses, LocalDateTime from, LocalDateTime to);

    long countByMemberIdAndStatusInAndStartTimeAfter(Long memberId, Collection<BookingStatus> statuses, LocalDateTime after);

    boolean existsByRoomId(Long roomId);
    boolean existsByMemberId(Long memberId);

    @Query("""
            select count(b) > 0 from Booking b
            where b.room.id = :roomId and b.status in :statuses
              and b.startTime < :end and b.endTime > :start
            """)
    boolean existsOverlap(@Param("roomId") Long roomId,
                          @Param("start") LocalDateTime start,
                          @Param("end") LocalDateTime end,
                          @Param("statuses") Collection<BookingStatus> statuses);
}
