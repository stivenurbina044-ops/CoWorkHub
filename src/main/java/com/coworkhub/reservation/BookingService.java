package com.coworkhub.reservation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.coworkhub.auth.AccountPrincipal;

import com.coworkhub.catalog.AdditionalService;
import com.coworkhub.catalog.AdditionalServiceRepository;
import com.coworkhub.catalog.Room;
import com.coworkhub.catalog.RoomRepository;
import com.coworkhub.member.Member;
import com.coworkhub.member.MemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(isolation = Isolation.READ_COMMITTED)
public class BookingService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Bogota");

    private static final List<ReservationStatus> ACTIVE_STATUSES =
            List.of(ReservationStatus.PENDING, ReservationStatus.CONFIRMED);

    private final MemberRepository members;
    private final RoomRepository rooms;
    private final ReservationRepository reservations;
    private final AdditionalServiceRepository services;
    private final Clock clock;

    BookingService(MemberRepository members, RoomRepository rooms, ReservationRepository reservations,
                   AdditionalServiceRepository services, Clock clock) {
        this.members = members;
        this.rooms = rooms;
        this.reservations = reservations;
        this.services = services;
        this.clock = clock;
    }

    public Booking create(long memberId, long roomId, LocalDateTime startsAt, LocalDateTime endsAt, int attendees,
                          List<ServiceSelection> selections) {
        Member member = lockMember(memberId);
        Room room = lockRoom(roomId);
        long minutes = validateSlot(startsAt, endsAt);
        var location = room.getLocation();
        if (startsAt.toLocalTime().isBefore(location.getOpeningTime())
                || endsAt.toLocalTime().isAfter(location.getClosingTime())) {
            throw new BookingException("RN-03", "La reserva queda fuera del horario de la sede");
        }
        if (!room.accommodates(attendees)) {
            throw new BookingException("RN-04", "La sala está inactiva o no tiene capacidad suficiente");
        }
        if (!member.canBook()) {
            throw new BookingException("RN-05", "El miembro está suspendido");
        }
        if (reservations.existsByRoom_IdAndStatusInAndStartsAtLessThanAndEndsAtGreaterThan(
                roomId, ACTIVE_STATUSES, endsAt, startsAt)) {
            throw new BookingException("RN-01", "La sala ya está reservada en ese horario");
        }
        long used = chargedMinutes(memberId, YearMonth.from(startsAt));
        if (reservations.countByMember_IdAndStatusInAndStartsAtGreaterThan(memberId, ACTIVE_STATUSES, now())
                >= member.maxActiveBookings()) {
            throw new BookingException("RN-06", "La reserva supera el límite de reservas activas del plan");
        }
        long remaining = Math.max(0, member.monthlyMinutes() - used);
        long overage = Math.max(0, minutes - remaining);
        BigDecimal rateMultiplier = BigDecimal.ONE.subtract(member.overageDiscount().movePointLeft(2));
        BigDecimal roomCost = room.getHourlyRate().multiply(rateMultiplier).multiply(BigDecimal.valueOf(overage))
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        var reservation = new Reservation(member, room, startsAt, endsAt, minutes, attendees, roomCost);
        for (ServiceSelection selection : selections) {
            reservation.addService(findService(selection.serviceId()), selection.quantity());
        }
        return reservations.save(reservation).view();
    }

    public Booking addService(long id, AccountPrincipal actor, ServiceSelection selection) {
        Reservation reservation = lockReservation(id, actor);
        reservation.requirePendingServices();
        reservation.addService(findService(selection.serviceId()), selection.quantity());
        return reservation.view();
    }

    public void removeService(long id, AccountPrincipal actor, long serviceId) {
        lockReservation(id, actor).removeService(serviceId);
    }

    private AdditionalService findService(long serviceId) {
        return services.findById(serviceId).orElseThrow(() -> notFound("El servicio adicional no existe"));
    }

    public Booking confirm(long id, AccountPrincipal actor) {
        Reservation reservation = lockReservation(id, actor);
        reservation.confirm();
        return reservation.view();
    }

    public Booking complete(long id, AccountPrincipal actor) {
        Reservation reservation = lockReservation(id, actor);
        reservation.complete();
        return reservation.view();
    }

    public Booking cancel(long id, AccountPrincipal actor) {
        Reservation reservation = lockReservation(id, actor);
        reservation.cancel(now());
        return reservation.view();
    }

    private Reservation lockReservation(long id, AccountPrincipal actor) {
        var ownership = reservations.ownership(id)
                .orElseThrow(() -> notFound("La reserva no existe"));
        actor.requireAccessTo(ownership.getMemberId());
        lockMember(ownership.getMemberId());
        lockRoom(ownership.getRoomId());
        return reservations.findById(id)
                .orElseThrow(() -> notFound("La reserva no existe"));
    }

    @Transactional(readOnly = true)
    public Booking find(long id, AccountPrincipal actor) {
        var reservation = reservations.findById(id)
                .orElseThrow(() -> notFound("La reserva no existe"));
        var booking = reservation.view();
        actor.requireAccessTo(booking.memberId());
        return booking;
    }

    @Transactional(readOnly = true)
    public List<Booking> list(Long memberId) {
        var found = memberId == null
                ? reservations.findAllByOrderByStartsAtDescIdDesc()
                : reservations.findByMember_IdOrderByStartsAtDescIdDesc(memberId);
        return found.stream().map(Reservation::view).toList();
    }

    @Transactional(readOnly = true)
    public List<Room.Summary> availability(LocalDateTime startsAt, LocalDateTime endsAt, Long locationId,
                                           int capacity) {
        validateSlot(startsAt, endsAt);
        return reservations.availableRooms(startsAt, endsAt, locationId, capacity,
                        startsAt.toLocalTime(), endsAt.toLocalTime(), ACTIVE_STATUSES)
                .stream().map(Room::summary).toList();
    }

    @Transactional(readOnly = true)
    public Balance balance(long memberId, YearMonth month) {
        Member member = members.findById(memberId)
                .orElseThrow(() -> notFound("El miembro no existe"));
        long used = chargedMinutes(memberId, month);
        long included = member.monthlyMinutes();
        return new Balance(month, included, used, Math.max(0, included - used), Math.max(0, used - included));
    }

    private long chargedMinutes(long memberId, YearMonth month) {
        return reservations.chargedMinutes(
                memberId, month.atDay(1).atStartOfDay(), month.plusMonths(1).atDay(1).atStartOfDay());
    }

    private long validateSlot(LocalDateTime startsAt, LocalDateTime endsAt) {
        if (startsAt == null || endsAt == null || !endsAt.isAfter(startsAt)
                || !startsAt.equals(startsAt.truncatedTo(ChronoUnit.MINUTES))
                || !endsAt.equals(endsAt.truncatedTo(ChronoUnit.MINUTES))) {
            throw new BookingException("RN-02", "Indicá un inicio y un fin válidos con precisión de minutos");
        }
        long minutes = Duration.between(startsAt, endsAt).toMinutes();
        if (!startsAt.toLocalDate().equals(endsAt.toLocalDate()) || minutes < 30 || minutes > 480
                || minutes % 30 != 0) {
            throw new BookingException("RN-02", "La reserva debe durar entre 30 minutos y 8 horas, en bloques de 30 minutos y el mismo día");
        }
        if (startsAt.isBefore(now().plusHours(1))) {
            throw new BookingException("RN-03", "La reserva requiere al menos una hora de anticipación");
        }
        return minutes;
    }

    private Member lockMember(long memberId) {
        return members.lockById(memberId).orElseThrow(() -> notFound("El miembro no existe"));
    }

    private Room lockRoom(long roomId) {
        return rooms.lockById(roomId).orElseThrow(() -> notFound("La sala no existe"));
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), BUSINESS_ZONE);
    }

    private static BookingException notFound(String message) {
        return new BookingException("NO_ENCONTRADO", message);
    }

    public record Booking(Long id, Long memberId, Long roomId, LocalDateTime startsAt, LocalDateTime endsAt,
                          ReservationStatus status, long chargedMinutes, LocalDateTime cancelledAt,
                          int attendees, BigDecimal roomCost, BigDecimal cancellationFee, BigDecimal servicesCost,
                          BigDecimal totalCost, List<ServiceLine> services) {
    }

    public record ServiceSelection(long serviceId, int quantity) {
    }

    public record ServiceLine(long serviceId, int quantity, BigDecimal appliedUnitPrice, BigDecimal subtotal) {
    }

    public record Balance(YearMonth month, long includedMinutes, long usedMinutes, long remainingMinutes, long overageMinutes) {
    }
}
