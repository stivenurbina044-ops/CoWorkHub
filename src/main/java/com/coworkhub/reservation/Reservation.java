package com.coworkhub.reservation;

import java.time.LocalDateTime;

import com.coworkhub.catalog.Room;
import com.coworkhub.member.Member;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Entity
@Table(name = "reservations", indexes = {
        @Index(name = "ix_reservation_room_slot", columnList = "room_id,status,starts_at"),
        @Index(name = "ix_reservation_member_month", columnList = "member_id,starts_at")
})
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(name = "starts_at", nullable = false)
    private LocalDateTime startsAt;

    @Column(name = "ends_at", nullable = false)
    private LocalDateTime endsAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReservationStatus status = ReservationStatus.CONFIRMED;

    @Column(nullable = false)
    private long chargedMinutes;

    private LocalDateTime cancelledAt;

    protected Reservation() {
    }

    Reservation(Member member, Room room, LocalDateTime startsAt, LocalDateTime endsAt, long chargedMinutes) {
        this.member = member;
        this.room = room;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.chargedMinutes = chargedMinutes;
    }

    void cancel(LocalDateTime now) {
        if (status == ReservationStatus.CANCELLED) {
            return;
        }
        if (!now.isBefore(startsAt)) {
            throw new BookingException("CANCELACION_FUERA_DE_PLAZO", "La reserva ya comenzó");
        }
        if (!now.isAfter(startsAt.minusHours(24))) {
            chargedMinutes = 0;
        }
        status = ReservationStatus.CANCELLED;
        cancelledAt = now;
    }

    BookingService.Booking view() {
        return new BookingService.Booking(
                id, member.getId(), room.getId(), startsAt, endsAt, status, chargedMinutes, cancelledAt);
    }
}
