package com.trindadeeesx.stocksentry.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import com.trindadeeesx.stocksentry.application.common.NotFoundException;
import com.trindadeeesx.stocksentry.application.auth.AuthService;
import com.trindadeeesx.stocksentry.application.common.RateLimiter;
import com.trindadeeesx.stocksentry.domain.user.User;
import com.trindadeeesx.stocksentry.infraestructure.persistence.UserRepository;
import com.trindadeeesx.stocksentry.infraestructure.security.SecurityUtils;
import com.trindadeeesx.stocksentry.web.dto.AuthResponse;
import com.trindadeeesx.stocksentry.web.dto.LoginRequest;
import com.trindadeeesx.stocksentry.web.dto.RegisterRequest;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

@Tag(name = "Auth", description = "Sign up, log in and read the current user.")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;
    private final UserRepository userRepository;
    private final SecurityUtils securityUtils;
    private final RateLimiter rateLimiter;

    @Operation(summary = "Log in", description = "Exchanges e-mail and password for a JWT.")
    @SecurityRequirements
    @PostMapping("/login")
    public AuthResponse login(@RequestBody @Valid LoginRequest request) {
        return authService.login(request);
    }

    @Operation(summary = "Sign up a company", description = "Creates the company (tenant) and its first ADMIN user, and returns a JWT. Limited to 5 sign-ups per IP per hour.")
    @SecurityRequirements
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@RequestBody @Valid RegisterRequest request, HttpServletRequest http) {
        // Público: limita por IP para ninguém criar empresas sem fim. O IP real
        // atrás de proxy vem de server.forward-headers-strategy.
        rateLimiter.check("register:" + http.getRemoteAddr(), 5, Duration.ofHours(1),
                "Muitos cadastros a partir deste endereço. Tente mais tarde.");
        return authService.register(request);
    }

    @Operation(summary = "Current user", description = "Returns the authenticated user and their company.")
    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me() {
        User u = userRepository.findById(securityUtils.getCurrentUserId())
                .orElseThrow(() -> new NotFoundException("User not found"));

        return ResponseEntity.ok(Map.of(
                "user", Map.of(
                        "id", u.getId(),
                        "name", u.getName(),
                        "email", u.getEmail(),
                        "role", u.getRole(),
                        "tenant", Map.of(
                                "id", u.getTenant().getId(),
                                "name", u.getTenant().getName(),
                                "slug", u.getTenant().getSlug()
                        )
                )
        ));
    }
}
