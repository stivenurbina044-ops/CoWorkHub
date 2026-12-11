package com.coworkhub.reservation;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import com.coworkhub.auth.AccountPrincipal;
import com.coworkhub.catalog.Room;
import com.coworkhub.member.Role;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@SecurityRequirement(name = "bearerAuth")
class BookingController {

    private final BookingService bookings;

    BookingController(BookingService bookings) {
        this.bookings = bookings;
    }

    @PostMapping("/api/reservas")
    @ResponseStatus(HttpStatus.CREATED)
    BookingService.Booking create(@AuthenticationPrincipal AccountPrincipal actor, @Valid @RequestBody NewBooking body) {
        actor.requireAccessTo(body.memberId());
        var services = body.services() == null ? List.<BookingService.ServiceSelection>of()
                : body.services().stream().map(ServiceInput::selection).toList();
        return bookings.create(body.memberId(), body.roomId(), body.startsAt(), body.endsAt(), body.attendees(), services);
    }

    @GetMapping("/api/reservas")
    List<BookingService.Booking> list(@AuthenticationPrincipal AccountPrincipal actor,
                                      @RequestParam(required = false) @Positive Long memberId) {
        if (memberId != null) {
            actor.requireAccessTo(memberId);
        }
        return bookings.list(actor.role() == Role.MEMBER ? actor.memberId() : memberId);
    }

    @GetMapping("/api/reservas/{id}")
    BookingService.Booking find(@AuthenticationPrincipal AccountPrincipal actor, @PathVariable @Positive long id) {
        return bookings.find(id, actor);
    }

    @PostMapping("/api/reservas/{id}/servicios")
    @ResponseStatus(HttpStatus.CREATED)
    BookingService.Booking addService(@AuthenticationPrincipal AccountPrincipal actor, @PathVariable @Positive long id,
                                      @Valid @RequestBody ServiceInput body) {
        return bookings.addService(id, actor, body.selection());
    }

    @DeleteMapping("/api/reservas/{id}/servicios/{servicioId}")
    void removeService(@AuthenticationPrincipal AccountPrincipal actor, @PathVariable @Positive long id,
                       @PathVariable @Positive long servicioId) {
        bookings.removeService(id, actor, servicioId);
    }

    @PostMapping("/api/reservas/{id}/confirmar")
    BookingService.Booking confirm(@AuthenticationPrincipal AccountPrincipal actor, @PathVariable @Positive long id) {
        return bookings.confirm(id, actor);
    }

    @PostMapping("/api/reservas/{id}/completar")
    BookingService.Booking complete(@AuthenticationPrincipal AccountPrincipal actor, @PathVariable @Positive long id) {
        return bookings.complete(id, actor);
    }

    @PostMapping("/api/reservas/{id}/cancelar")
    BookingService.Booking cancel(@AuthenticationPrincipal AccountPrincipal actor, @PathVariable @Positive long id) {
        return bookings.cancel(id, actor);
    }

    @GetMapping("/api/disponibilidad")
    List<Room.Summary> availability(@RequestParam LocalDateTime startsAt, @RequestParam LocalDateTime endsAt,
                                    @RequestParam(required = false) @Positive Long locationId,
                                    @RequestParam(defaultValue = "1") @Positive int capacity) {
        return bookings.availability(startsAt, endsAt, locationId, capacity);
    }

    @GetMapping("/api/miembros/{id}/saldo")
    BookingService.Balance balance(@AuthenticationPrincipal AccountPrincipal actor, @PathVariable @Positive long id,
                                   @RequestParam YearMonth mes) {
        actor.requireAccessTo(id);
        return bookings.balance(id, mes);
    }

    record NewBooking(@NotNull @Positive Long memberId, @NotNull @Positive Long roomId,
                      @NotNull LocalDateTime startsAt, @NotNull LocalDateTime endsAt,
                      @NotNull @Positive Integer attendees, List<@NotNull @Valid ServiceInput> services) {
    }

    record ServiceInput(@NotNull @Positive Long serviceId, @NotNull @Positive Integer quantity) {
        BookingService.ServiceSelection selection() {
            return new BookingService.ServiceSelection(serviceId, quantity);
        }
    }
}
