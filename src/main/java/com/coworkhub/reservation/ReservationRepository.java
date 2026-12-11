package com.coworkhub.reservation;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.coworkhub.catalog.Room;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ReservationRepository extends JpaRepository<Reservation, Long> {

    boolean existsByRoom_IdAndStatusInAndStartsAtLessThanAndEndsAtGreaterThan(
            long roomId, Collection<ReservationStatus> statuses, LocalDateTime endsAt, LocalDateTime startsAt);

    @Query("""
            select coalesce(sum(r.chargedMinutes), 0) from Reservation r
            where r.member.id = :memberId and r.startsAt >= :monthStart and r.startsAt < :monthEnd
            """)
    long chargedMinutes(@Param("memberId") long memberId, @Param("monthStart") LocalDateTime monthStart,
                        @Param("monthEnd") LocalDateTime monthEnd);

    long countByMember_IdAndStatusInAndStartsAtGreaterThan(
            long memberId, Collection<ReservationStatus> statuses, LocalDateTime now);

    @EntityGraph(attributePaths = "items")
    List<Reservation> findAllByOrderByStartsAtDescIdDesc();

    @EntityGraph(attributePaths = "items")
    List<Reservation> findByMember_IdOrderByStartsAtDescIdDesc(long memberId);

    @Query("""
            select room from Room room
            where (:locationId is null or room.location.id = :locationId)
              and room.location.openingTime <= :openingTime
              and room.location.closingTime >= :closingTime
              and room.active = true
              and room.capacity >= :capacity
              and not exists (
                  select r.id from Reservation r
                  where r.room = room and r.status in :statuses
                    and r.startsAt < :endsAt and r.endsAt > :startsAt
              )
            order by room.id
            """)
    List<Room> availableRooms(@Param("startsAt") LocalDateTime startsAt, @Param("endsAt") LocalDateTime endsAt,
                              @Param("locationId") Long locationId, @Param("capacity") int capacity,
                              @Param("openingTime") LocalTime openingTime, @Param("closingTime") LocalTime closingTime,
                              @Param("statuses") Collection<ReservationStatus> statuses);

    interface Ownership {
        long getMemberId();
        long getRoomId();
    }

    @Query("select r.member.id as memberId, r.room.id as roomId from Reservation r where r.id = :id")
    Optional<Ownership> ownership(@Param("id") long id);
}
