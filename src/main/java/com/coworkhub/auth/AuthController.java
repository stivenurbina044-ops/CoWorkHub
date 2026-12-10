package com.coworkhub.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@RequestMapping("/api/auth")
class AuthController {

    private final AuthService auth;

    AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/login")
    AuthService.Login login(@Valid @RequestBody Credentials credentials) {
        return auth.login(credentials.username(), credentials.password());
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    AccountPrincipal me(@AuthenticationPrincipal AccountPrincipal account) {
        return account;
    }

    record Credentials(@NotBlank @Size(max = 255) String username,
                       @NotBlank @Size(max = 72) String password) {
    }
}
