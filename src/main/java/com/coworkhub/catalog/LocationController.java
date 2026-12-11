package com.coworkhub.catalog;

import java.time.LocalTime;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sedes")
@SecurityRequirement(name = "bearerAuth")
class LocationController
        extends CatalogController<Location, LocationController.Input, LocationController.View> {

    LocationController(LocationRepository repository) {
        super(repository);
    }

    @Override
    protected Location newEntity(Input input) {
        return new Location(input.name(), input.city(), input.address(), input.openingTime(), input.closingTime());
    }

    @Override
    protected void assign(Location entity, Input input) {
        entity.update(input.name(), input.city(), input.address(), input.openingTime(), input.closingTime());
    }

    @Override
    protected View view(Location entity) {
        return new View(entity.getId(), entity.getName(), entity.getCity(), entity.getAddress(),
                entity.getOpeningTime(), entity.getClosingTime());
    }

    record Input(@NotBlank @Size(max = 255) String name,
                 @NotBlank @Size(max = 255) String city,
                 @NotBlank @Size(max = 255) String address,
                 @NotNull LocalTime openingTime, @NotNull LocalTime closingTime) {
    }

    record View(Long id, String name, String city, String address, LocalTime openingTime, LocalTime closingTime) {
    }
}
