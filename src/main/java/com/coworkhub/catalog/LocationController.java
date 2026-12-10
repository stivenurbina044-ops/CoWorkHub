package com.coworkhub.catalog;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.NotBlank;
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
        return new Location(input.name(), input.address());
    }

    @Override
    protected void assign(Location entity, Input input) {
        entity.update(input.name(), input.address());
    }

    @Override
    protected View view(Location entity) {
        return new View(entity.getId(), entity.getName(), entity.getAddress());
    }

    record Input(@NotBlank @Size(max = 255) String name,
                 @NotBlank @Size(max = 255) String address) {
    }

    record View(Long id, String name, String address) {
    }
}
