package com.coworkhub.auth;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import com.coworkhub.member.UserAccount;
import com.coworkhub.member.UserAccountRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Duration TOKEN_LIFETIME = Duration.ofHours(1);

    private final UserAccountRepository accounts;
    private final PasswordEncoder passwords;
    private final Clock clock;
    private final String dummyHash;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    AuthService(UserAccountRepository accounts, PasswordEncoder passwords, Clock clock) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.clock = clock;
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
        Instant now = clock.instant();
        Instant expiresAt = now.plus(TOKEN_LIFETIME);
        byte[] secret = new byte[32];
        random.nextBytes(secret);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
        sessions.values().removeIf(session -> !session.expiresAt().isAfter(now));
        sessions.put(token, new Session(principal, expiresAt));
        return new Login(token, "Bearer", TOKEN_LIFETIME.toSeconds(), principal);
    }

    Optional<AccountPrincipal> authenticate(String token) {
        Session session = sessions.get(token);
        if (session == null) {
            return Optional.empty();
        }
        if (!session.expiresAt().isAfter(clock.instant())) {
            sessions.remove(token, session);
            return Optional.empty();
        }
        return Optional.of(session.principal());
    }

    private record Session(AccountPrincipal principal, Instant expiresAt) {
    }

    public record Login(String token, String tokenType, long expiresIn, AccountPrincipal account) {
    }
}
