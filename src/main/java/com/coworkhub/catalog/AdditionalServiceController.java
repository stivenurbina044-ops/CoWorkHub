package com.coworkhub.catalog;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/servicios-adicionales")
@SecurityRequirement(name = "bearerAuth")
class AdditionalServiceController
        extends CatalogController<AdditionalService, AdditionalServiceController.Input, AdditionalServiceController.View> {

    AdditionalServiceController(AdditionalServiceRepository repository) {
        super(repository);
    }

    @Override
    protected AdditionalService newEntity(Input input) {
        return new AdditionalService(input.name(), input.unitPrice());
    }

    @Override
    protected void assign(AdditionalService entity, Input input) {
        entity.update(input.name(), input.unitPrice());
    }

    @Override
    protected View view(AdditionalService entity) {
        return new View(entity.getId(), entity.getName(), entity.getUnitPrice());
    }

    record Input(@NotBlank @Size(max = 255) String name,
                 @NotNull @PositiveOrZero @Digits(integer = 10, fraction = 2) BigDecimal unitPrice) {
    }

    record View(Long id, String name, BigDecimal unitPrice) {
    }
}
