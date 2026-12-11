package com.coworkhub.auth;

import com.coworkhub.member.Role;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
class AuthController {

    private final AuthService auth;

    AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping({"/auth/login", "/api/auth/login"})
    AuthService.Login login(@Valid @RequestBody Credentials credentials) {
        return auth.login(credentials.username(), credentials.password());
    }

    @GetMapping("/api/auth/me")
    @SecurityRequirement(name = "bearerAuth")
    AccountPrincipal me(@AuthenticationPrincipal AccountPrincipal account) {
        return account;
    }

    @GetMapping("/auth/perfil")
    @SecurityRequirement(name = "bearerAuth")
    Profile profile(@AuthenticationPrincipal AccountPrincipal account) {
        return new Profile(account.username(), account.role(), account.memberId());
    }

    record Profile(String usuario, Role rol, Long miembroId) {
    }

    record Credentials(@NotBlank @Size(max = 255) String username,
                       @NotBlank @Size(max = 72) String password) {
    }
}
