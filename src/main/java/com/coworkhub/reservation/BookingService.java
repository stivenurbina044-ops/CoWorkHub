package com.coworkhub.reservation;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.coworkhub.auth.AccountPrincipal;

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

    private final MemberRepository members;
    private final RoomRepository rooms;
    private final ReservationRepository reservations;
    private final Clock clock;

    BookingService(MemberRepository members, RoomRepository rooms, ReservationRepository reservations, Clock clock) {
        this.members = members;
        this.rooms = rooms;
        this.reservations = reservations;
        this.clock = clock;
    }

    public Booking create(long memberId, long roomId, LocalDateTime startsAt, LocalDateTime endsAt) {
        Member member = lockMember(memberId);
        Room room = lockRoom(roomId);
        long minutes = validateSlot(startsAt, endsAt);
        if (!member.canBook()) {
            throw new BookingException("RN-05", "El miembro está suspendido");
        }
        if (reservations.existsByRoom_IdAndStatusAndStartsAtLessThanAndEndsAtGreaterThan(
                roomId, ReservationStatus.CONFIRMED, endsAt, startsAt)) {
            throw new BookingException("RN-01", "La sala ya está reservada en ese horario");
        }
        long used = chargedMinutes(memberId, YearMonth.from(startsAt));
        if (minutes > member.monthlyMinutes() - used) {
            throw new BookingException("SALDO_INSUFICIENTE", "La reserva supera las horas disponibles del plan");
        }
        return reservations.save(new Reservation(member, room, startsAt, endsAt, minutes)).view();
    }

    public Booking cancel(long id, AccountPrincipal actor) {
        var ownership = reservations.ownership(id)
                .orElseThrow(() -> notFound("La reserva no existe"));
        actor.requireAccessTo(ownership.getMemberId());
        lockMember(ownership.getMemberId());
        lockRoom(ownership.getRoomId());
        Reservation reservation = reservations.findById(id)
                .orElseThrow(() -> notFound("La reserva no existe"));
        reservation.cancel(now());
        return reservation.view();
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
        return reservations.availableRooms(startsAt, endsAt, locationId, capacity, ReservationStatus.CONFIRMED)
                .stream().map(Room::summary).toList();
    }

    @Transactional(readOnly = true)
    public Balance balance(long memberId, YearMonth month) {
        Member member = members.findById(memberId)
                .orElseThrow(() -> notFound("El miembro no existe"));
        long used = chargedMinutes(memberId, month);
        long included = member.monthlyMinutes();
        return new Balance(month, included, used, Math.max(0, included - used));
    }

    private long chargedMinutes(long memberId, YearMonth month) {
        return reservations.chargedMinutes(
                memberId, month.atDay(1).atStartOfDay(), month.plusMonths(1).atDay(1).atStartOfDay());
    }

    private long validateSlot(LocalDateTime startsAt, LocalDateTime endsAt) {
        if (startsAt == null || endsAt == null || !endsAt.isAfter(startsAt)
                || !startsAt.equals(startsAt.truncatedTo(ChronoUnit.MINUTES))
                || !endsAt.equals(endsAt.truncatedTo(ChronoUnit.MINUTES))) {
            throw new BookingException("HORARIO_INVALIDO", "Indicá un inicio y un fin válidos con precisión de minutos");
        }
        if (!startsAt.isAfter(now())) {
            throw new BookingException("HORARIO_PASADO", "El inicio de la reserva debe estar en el futuro");
        }
        return Duration.between(startsAt, endsAt).toMinutes();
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
                          ReservationStatus status, long chargedMinutes, LocalDateTime cancelledAt) {
    }

    public record Balance(YearMonth month, long includedMinutes, long usedMinutes, long remainingMinutes) {
    }
}
