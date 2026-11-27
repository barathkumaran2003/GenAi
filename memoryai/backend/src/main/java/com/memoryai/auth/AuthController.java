package com.memoryai.auth;

import com.memoryai.common.ApiException;
import com.memoryai.security.JwtService;
import com.memoryai.user.User;
import com.memoryai.user.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthController(UserRepository users, RefreshTokenRepository refreshTokens, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthDtos.AuthResponse> register(@Valid @RequestBody AuthDtos.RegisterRequest r) {
        if (users.existsByEmailIgnoreCase(r.email()))
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        User u = new User();
        u.setName(r.name().trim());
        u.setEmail(r.email().trim().toLowerCase());
        u.setPasswordHash(encoder.encode(r.password()));
        u.setRole("USER");
        u.setStatus("ACTIVE");
        users.save(u);
        return ResponseEntity.status(HttpStatus.CREATED).body(issue(u));
    }

    @PostMapping("/login")
    public AuthDtos.AuthResponse login(@Valid @RequestBody AuthDtos.LoginRequest r) {
        User u = users.findByEmailIgnoreCase(r.email().trim().toLowerCase()).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        if (!encoder.matches(r.password(), u.getPasswordHash()))
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        return issue(u);
    }

    @PostMapping("/refresh")
    public AuthDtos.AuthResponse refresh(@Valid @RequestBody AuthDtos.RefreshRequest r) {
        String hash = hash(r.refreshToken());
        RefreshToken rt = refreshTokens.findByTokenHash(hash).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));
        if (rt.getRevokedAt() != null || rt.getExpiresAt().isBefore(Instant.now()))
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token expired");
        rt.setRevokedAt(Instant.now());
        refreshTokens.save(rt);
        User u = users.findById(rt.getUserId()).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid session"));
        return issue(u);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody AuthDtos.RefreshRequest r) {
        refreshTokens.findByTokenHash(hash(r.refreshToken())).ifPresent(t -> {
            t.setRevokedAt(Instant.now());
            refreshTokens.save(t);
        });
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgot() {
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> reset() {
        return ResponseEntity.accepted().build();
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(Authentication a) {
        if (a == null) throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required");
        return users.findByEmailIgnoreCase(a.getName()).map(u -> ResponseEntity.ok(java.util.Map.of("id", u.getId(), "name", u.getName(), "email", u.getEmail(), "role", u.getRole()))).orElseThrow();
    }

    private AuthDtos.AuthResponse issue(User u) {
        byte[] bytes = new byte[48];
        new SecureRandom().nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        RefreshToken rt = new RefreshToken();
        rt.setId(UUID.randomUUID());
        rt.setUserId(u.getId());
        rt.setTokenHash(hash(raw));
        rt.setExpiresAt(Instant.now().plusSeconds(30 * 24 * 3600));
        rt.setCreatedAt(Instant.now());
        refreshTokens.save(rt);
        return new AuthDtos.AuthResponse(jwt.createToken(u.getId(), u.getEmail(), u.getRole()), raw, u.getName(), u.getEmail(), u.getRole());
    }

    private static String hash(String value) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder b = new StringBuilder();
            for (byte x : d) b.append(String.format("%02x", x));
            return b.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
