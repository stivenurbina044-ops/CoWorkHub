package com.coworkhub.reservation;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ReservationRepository extends JpaRepository<Reservation, Long> {

    boolean existsByRoom_IdAndStatusAndStartsAtLessThanAndEndsAtGreaterThan(
            long roomId, ReservationStatus status, LocalDateTime endsAt, LocalDateTime startsAt);

    @Query("""
            select coalesce(sum(r.chargedMinutes), 0) from Reservation r
            where r.member.id = :memberId and r.startsAt >= :monthStart and r.startsAt < :monthEnd
            """)
    long chargedMinutes(@Param("memberId") long memberId, @Param("monthStart") LocalDateTime monthStart,
                        @Param("monthEnd") LocalDateTime monthEnd);

    List<Reservation> findAllByOrderByStartsAtDescIdDesc();

    List<Reservation> findByMember_IdOrderByStartsAtDescIdDesc(long memberId);

    interface Ownership {
        long getMemberId();
        long getRoomId();
    }

    @Query("select r.member.id as memberId, r.room.id as roomId from Reservation r where r.id = :id")
    Optional<Ownership> ownership(@Param("id") long id);
}
