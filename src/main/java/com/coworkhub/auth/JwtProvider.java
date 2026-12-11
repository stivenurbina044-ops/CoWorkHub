package com.coworkhub.auth;

import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.Date;
import java.util.Optional;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import com.coworkhub.member.Role;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class JwtProvider {

    static final Duration LIFETIME = Duration.ofMinutes(60);
    private static final String ISSUER = "coworkhub";

    private final Clock clock;
    private final SecretKey key;
    private final JwtParser parser;

    JwtProvider(@Value("${coworkhub.jwt.secret}") String secret, Clock clock) {
        this.clock = clock;
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(secret.strip());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("JWT_SECRET debe ser la salida en Base64 de openssl rand -base64 32, sin comillas", exception);
        }
        if (bytes.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET debe contener al menos 32 bytes codificados en Base64");
        }
        this.key = new SecretKeySpec(bytes, "HmacSHA256");
        this.parser = Jwts.parserBuilder()
                .setClock(() -> Date.from(clock.instant()))
                .setSigningKey(key)
                .requireIssuer(ISSUER)
                .setCompressionCodecResolver(header -> {
                    if (header.getCompressionAlgorithm() != null) {
                        throw new JwtException("El JWT no admite compresión");
                    }
                    return null;
                })
                .build();
    }

    String issue(AccountPrincipal principal) {
        var now = clock.instant();
        return Jwts.builder()
                .setIssuer(ISSUER)
                .setSubject(principal.username())
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(now.plus(LIFETIME)))
                .claim("rol", principal.role().name())
                .claim("miembroId", principal.memberId())
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    Optional<AccountPrincipal> authenticate(String token) {
        try {
            var signed = parser.parseClaimsJws(token);
            var claims = signed.getBody();
            if (!"HS256".equals(signed.getHeader().getAlgorithm()) || claims.getExpiration() == null
                    || !claims.getExpiration().toInstant().isAfter(clock.instant())
                    || claims.getSubject() == null || claims.getSubject().isBlank()) {
                return Optional.empty();
            }
            String roleName = claims.get("rol", String.class);
            if (roleName == null) {
                return Optional.empty();
            }
            var role = Role.valueOf(roleName);
            Long memberId = claims.get("miembroId", Long.class);
            if (role == Role.MEMBER && (memberId == null || memberId <= 0)) {
                return Optional.empty();
            }
            return Optional.of(new AccountPrincipal(claims.getSubject(), role, memberId));
        } catch (JwtException | IllegalArgumentException exception) {
            return Optional.empty();
        }
    }
}
