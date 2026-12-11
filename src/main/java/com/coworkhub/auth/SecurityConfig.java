package com.coworkhub.auth;

import java.io.IOException;
import java.time.Clock;
import java.util.List;

import com.coworkhub.common.ApiError;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

@Configuration
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
class SecurityConfig {

    private static final String[] CATALOGS = {
            "/api/sedes/**", "/api/salas/**", "/api/equipamientos/**",
            "/api/servicios-adicionales/**", "/api/planes/**"
    };

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http, JwtProvider tokens, Clock clock, ObjectMapper json) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(config -> config.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(config -> config
                        .requestMatchers(HttpMethod.POST, "/auth/login", "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/auth/perfil").authenticated()
                        .requestMatchers(HttpMethod.POST, CATALOGS).hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, CATALOGS).hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, CATALOGS).hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/miembros").hasAnyRole("ADMIN", "RECEPTIONIST")
                        .requestMatchers(HttpMethod.POST, "/api/miembros").hasAnyRole("ADMIN", "RECEPTIONIST")
                        .requestMatchers(HttpMethod.PATCH, "/api/miembros/{id}/estado")
                        .hasAnyRole("ADMIN", "RECEPTIONIST")
                        .requestMatchers(HttpMethod.POST, "/api/reservas/{id}/confirmar", "/api/reservas/{id}/completar")
                                .hasAnyRole("ADMIN", "RECEPTIONIST")
                        .requestMatchers("/api/**").hasAnyRole("ADMIN", "RECEPTIONIST", "MEMBER")
                        .anyRequest().permitAll())
                .exceptionHandling(config -> config
                        .authenticationEntryPoint((request, response, exception) -> {
                            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
                            writeError(response, json, clock, HttpStatus.UNAUTHORIZED,
                                    "NO_AUTENTICADO", "Se requiere un token válido");
                        })
                        .accessDeniedHandler((request, response, exception) -> writeError(response, json, clock,
                                HttpStatus.FORBIDDEN, "ACCESO_DENEGADO", "No tenés permiso para esta operación")))
                .addFilterBefore(new BearerFilter(tokens), AnonymousAuthenticationFilter.class)
                .build();
    }

    private static void writeError(HttpServletResponse response, ObjectMapper json, Clock clock,
                                   HttpStatus status, String code, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        json.writeValue(response.getOutputStream(), new ApiError(message, code, clock.instant()));
    }

    private static class BearerFilter extends OncePerRequestFilter {

        private final JwtProvider tokens;

        BearerFilter(JwtProvider tokens) {
            this.tokens = tokens;
        }

        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws ServletException, IOException {
            String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (authorization != null && authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
                tokens.authenticate(authorization.substring(7)).ifPresent(principal -> {
                    var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + principal.role().name()));
                    var context = SecurityContextHolder.createEmptyContext();
                    context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                            principal, null, authorities));
                    SecurityContextHolder.setContext(context);
                });
            }
            chain.doFilter(request, response);
        }
    }
}
