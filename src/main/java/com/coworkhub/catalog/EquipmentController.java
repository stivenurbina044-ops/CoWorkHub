package com.coworkhub.catalog;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/equipamientos")
@SecurityRequirement(name = "bearerAuth")
class EquipmentController
        extends CatalogController<Equipment, EquipmentController.Input, EquipmentController.View> {

    EquipmentController(EquipmentRepository repository) {
        super(repository);
    }

    @Override
    protected Equipment newEntity(Input input) {
        return new Equipment(input.name());
    }

    @Override
    protected void assign(Equipment entity, Input input) {
        entity.update(input.name());
    }

    @Override
    protected View view(Equipment entity) {
        return new View(entity.getId(), entity.getName());
    }

    record Input(@NotBlank @Size(max = 255) String name) {
    }

    record View(Long id, String name) {
    }
}
