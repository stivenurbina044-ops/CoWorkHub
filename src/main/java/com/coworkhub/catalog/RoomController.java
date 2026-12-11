package com.coworkhub.catalog;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

import com.coworkhub.reservation.BookingException;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/salas")
@SecurityRequirement(name = "bearerAuth")
class RoomController extends CatalogController<Room, RoomController.Input, Room.Summary> {

    private final LocationRepository locations;
    private final EquipmentRepository equipment;

    RoomController(RoomRepository rooms, LocationRepository locations, EquipmentRepository equipment) {
        super(rooms);
        this.locations = locations;
        this.equipment = equipment;
    }

    @Override
    protected Room newEntity(Input input) {
        Room room = new Room();
        assign(room, input);
        return room;
    }

    @Override
    protected void assign(Room room, Input input) {
        var location = locations.findById(input.locationId())
                .orElseThrow(() -> new BookingException("NO_ENCONTRADO", "La sede no existe"));
        var equipmentIds = input.equipmentIds() == null ? Set.<Long>of() : input.equipmentIds();
        var items = equipment.findAllById(equipmentIds);
        if (items.size() != equipmentIds.size()) {
            throw new BookingException("NO_ENCONTRADO", "Algún equipamiento no existe");
        }
        room.update(input.name(), input.type(), input.capacity(), input.hourlyRate(), input.active(),
                location, new HashSet<>(items));
    }

    @Override
    protected Room.Summary view(Room room) {
        return room.summary();
    }

    record Input(@NotBlank @Size(max = 255) String name, @NotNull RoomType type, @NotNull @Positive Integer capacity,
                 @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal hourlyRate,
                 @NotNull Boolean active,
                 @NotNull @Positive Long locationId, Set<@NotNull @Positive Long> equipmentIds) {
    }
}
