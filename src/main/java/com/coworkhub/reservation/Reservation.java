package com.coworkhub.reservation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.coworkhub.catalog.AdditionalService;

import com.coworkhub.catalog.Room;
import com.coworkhub.member.Member;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;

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
    private ReservationStatus status = ReservationStatus.PENDING;

    @Column(nullable = false)
    private long chargedMinutes;

    @Column(nullable = false)
    private int attendees;

    @Column(nullable = false, precision = 16, scale = 2)
    private BigDecimal roomCost;

    @Column(nullable = false, precision = 16, scale = 2)
    private BigDecimal cancellationFee = BigDecimal.ZERO.setScale(2);

    @OneToMany(mappedBy = "reservation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BookingItem> items = new ArrayList<>();

    @Column(nullable = false, precision = 24, scale = 2)
    private BigDecimal servicesCost = BigDecimal.ZERO.setScale(2);

    @Column(nullable = false, precision = 24, scale = 2)
    private BigDecimal totalCost;

    private LocalDateTime cancelledAt;

    protected Reservation() {
    }

    Reservation(Member member, Room room, LocalDateTime startsAt, LocalDateTime endsAt, long chargedMinutes,
                int attendees, BigDecimal roomCost) {
        this.member = member;
        this.room = room;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.chargedMinutes = chargedMinutes;
        this.attendees = attendees;
        this.roomCost = roomCost;
        this.totalCost = roomCost;
    }

    void addService(AdditionalService service, int quantity) {
        requirePendingServices();
        if (items.stream().anyMatch(item -> item.serviceId().equals(service.getId()))) {
            throw new BookingException("SERVICIO_DUPLICADO", "El servicio ya está en la reserva");
        }
        items.add(new BookingItem(this, service, quantity));
        recalculateCost();
    }

    void removeService(long serviceId) {
        requirePendingServices();
        if (!items.removeIf(item -> item.serviceId().equals(serviceId))) {
            throw new BookingException("NO_ENCONTRADO", "El servicio no está en la reserva");
        }
        recalculateCost();
    }

    void requirePendingServices() {
        if (status != ReservationStatus.PENDING) {
            throw new BookingException("RN-10", "Solo se pueden cambiar servicios de reservas pendientes");
        }
    }

    private void recalculateCost() {
        servicesCost = items.stream().map(BookingItem::cost).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        totalCost = roomCost.add(servicesCost);
    }

    void confirm() {
        if (status != ReservationStatus.PENDING) {
            throw new BookingException("RN-09", "Solo se pueden confirmar reservas pendientes");
        }
        status = ReservationStatus.CONFIRMED;
    }

    void complete() {
        if (status != ReservationStatus.CONFIRMED) {
            throw new BookingException("RN-09", "Solo se pueden completar reservas confirmadas");
        }
        status = ReservationStatus.COMPLETED;
    }

    void cancel(LocalDateTime now) {
        if (status != ReservationStatus.PENDING && status != ReservationStatus.CONFIRMED) {
            throw new BookingException("RN-09", "Solo se pueden cancelar reservas pendientes o confirmadas");
        }
        if (now.isAfter(startsAt.minusHours(2))) {
            throw new BookingException("RN-08", "La cancelación requiere al menos dos horas de anticipación");
        }
        if (!now.isAfter(startsAt.minusHours(24))) {
            chargedMinutes = 0;
        } else {
            cancellationFee = roomCost.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP);
        }
        status = ReservationStatus.CANCELLED;
        cancelledAt = now;
    }

    BookingService.Booking view() {
        return new BookingService.Booking(
                id, member.getId(), room.getId(), startsAt, endsAt, status, chargedMinutes, cancelledAt, attendees,
                roomCost, cancellationFee, servicesCost, totalCost, items.stream().map(BookingItem::view).toList());
    }
}
