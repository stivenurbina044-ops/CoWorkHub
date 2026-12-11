package com.coworkhub.auth;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import com.coworkhub.member.UserAccount;
import com.coworkhub.member.UserAccountRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserAccountRepository accounts;
    private final PasswordEncoder passwords;
    private final JwtProvider tokens;
    private final String dummyHash;

    AuthService(UserAccountRepository accounts, PasswordEncoder passwords, JwtProvider tokens) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.tokens = tokens;
        this.dummyHash = passwords.encode("dummy-password");
    }

    @Transactional(readOnly = true)
    public Login login(String username, String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadCredentialsException("Usuario o contraseña incorrectos");
        }
        Optional<UserAccount> found = accounts.findByUsername(username);
        String hash = found.map(UserAccount::getPasswordHash).orElse(dummyHash);
        if (!passwords.matches(password, hash) || found.isEmpty()) {
            throw new BadCredentialsException("Usuario o contraseña incorrectos");
        }

        UserAccount account = found.orElseThrow();
        var principal = new AccountPrincipal(account.getUsername(), account.getRole(), account.getMemberId());
        return new Login(tokens.issue(principal), "Bearer", JwtProvider.LIFETIME.toSeconds(), principal);
    }

    public record Login(String token, String tokenType, long expiresIn, AccountPrincipal account) {
    }
}
