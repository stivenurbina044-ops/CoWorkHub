package com.coworkhub.member;

import java.nio.charset.StandardCharsets;
import java.util.List;

import com.coworkhub.auth.AccountPrincipal;
import com.coworkhub.reservation.BookingException;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/miembros")
@SecurityRequirement(name = "bearerAuth")
class MemberController {

    private final MemberRepository members;
    private final MembershipPlanRepository plans;
    private final UserAccountRepository accounts;
    private final PasswordEncoder passwords;

    MemberController(MemberRepository members, MembershipPlanRepository plans, UserAccountRepository accounts,
                     PasswordEncoder passwords) {
        this.members = members;
        this.plans = plans;
        this.accounts = accounts;
        this.passwords = passwords;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Member.Profile register(@Valid @RequestBody Registration input) {
        if (input.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BookingException("SOLICITUD_INVALIDA", "La contraseña puede ocupar hasta 72 bytes");
        }
        var plan = plans.findById(input.planId())
                .orElseThrow(() -> new BookingException("NO_ENCONTRADO", "El plan no existe"));
        var member = members.save(new Member(input.document(), input.name(), input.email(), plan));
        accounts.save(new UserAccount(input.username(), passwords.encode(input.password()), Role.MEMBER, member));
        return member.profile();
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<Member.Profile> list() {
        return members.findAll(Sort.by("id")).stream().map(Member::profile).toList();
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public Member.Profile get(@PathVariable @Positive long id, @AuthenticationPrincipal AccountPrincipal actor) {
        actor.requireAccessTo(id);
        return members.findById(id).orElseThrow(MemberController::notFound).profile();
    }

    @PatchMapping("/{id}/estado")
    @Transactional
    public Member.Profile updateStatus(@PathVariable @Positive long id, @Valid @RequestBody StatusChange input) {
        Member member = members.lockById(id).orElseThrow(MemberController::notFound);
        member.changeStatus(input.status());
        return member.profile();
    }

    private static BookingException notFound() {
        return new BookingException("NO_ENCONTRADO", "El miembro no existe");
    }

    record Registration(@NotBlank @Size(max = 255) String document, @NotBlank @Size(max = 255) String name,
                        @NotBlank @Email @Size(max = 255) String email, @NotNull @Positive Long planId,
                        @NotBlank @Size(max = 255) String username, @NotBlank @Size(min = 8, max = 72) String password) {
    }

    record StatusChange(@NotNull MemberStatus status) {
    }
}
