package com.coworkhub.member;

import com.coworkhub.catalog.CatalogController;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/planes")
@SecurityRequirement(name = "bearerAuth")
class MembershipPlanController
        extends CatalogController<MembershipPlan, MembershipPlanController.Input, MembershipPlanController.View> {

    MembershipPlanController(MembershipPlanRepository repository) {
        super(repository);
    }

    @Override
    protected MembershipPlan newEntity(Input input) {
        return new MembershipPlan(input.name(), input.monthlyHours());
    }

    @Override
    protected void assign(MembershipPlan entity, Input input) {
        entity.update(input.name(), input.monthlyHours());
    }

    @Override
    protected View view(MembershipPlan entity) {
        return new View(entity.getId(), entity.getName(), entity.getMonthlyHours());
    }

    record Input(@NotBlank @Size(max = 255) String name,
                 @NotNull @PositiveOrZero Integer monthlyHours) {
    }

    record View(Long id, String name, Integer monthlyHours) {
    }
}
