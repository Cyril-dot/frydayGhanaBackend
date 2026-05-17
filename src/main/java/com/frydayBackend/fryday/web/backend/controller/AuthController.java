package com.frydayBackend.fryday.web.backend.controller;

import com.frydayBackend.fryday.web.backend.dto.AuthDto;
import com.frydayBackend.fryday.web.backend.exception.RateLimitException;
import com.frydayBackend.fryday.web.backend.model.User;
import com.frydayBackend.fryday.web.backend.service.AuthService;
import io.github.bucket4j.*;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    // Per-IP rate limit buckets
    private final Map<String, Bucket> loginBuckets = new ConcurrentHashMap<>();

    @PostMapping("/register")
    public ResponseEntity<AuthDto.AuthResponse> register(
            @Valid @RequestBody AuthDto.RegisterRequest request,
            HttpServletResponse response) {
        AuthDto.AuthResponse auth = authService.register(request);
        setRefreshCookie(response, auth);
        return ResponseEntity.status(201).body(auth);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthDto.AuthResponse> login(
            @Valid @RequestBody AuthDto.LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse response) {

        // Rate limiting
        String ip = httpRequest.getRemoteAddr();
        Bucket bucket = loginBuckets.computeIfAbsent(ip, k ->
                Bucket.builder()
                        .addLimit(Bandwidth.builder()
                                .capacity(5)
                                .refillIntervally(5, Duration.ofMinutes(15))
                                .build())
                        .build()
        );
        if (!bucket.tryConsume(1)) {
            throw new RateLimitException("Too many login attempts. Try again in 15 minutes.");
        }

        AuthDto.AuthResponse auth = authService.login(request);
        setRefreshCookie(response, auth);
        return ResponseEntity.ok(auth);
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthDto.AuthResponse> refresh(
            HttpServletRequest request,
            HttpServletResponse response) {
        String refreshToken = extractRefreshCookie(request);
        AuthDto.AuthResponse auth = authService.refreshToken(refreshToken);
        setRefreshCookie(response, auth);
        return ResponseEntity.ok(auth);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletResponse response) {
        Cookie cookie = new Cookie("refreshToken", "");
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        cookie.setPath("/api/v1/auth/refresh");
        cookie.setMaxAge(0);
        response.addCookie(cookie);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public ResponseEntity<AuthDto.UserProfile> me(@AuthenticationPrincipal UserDetails userDetails) {
        User user = authService.getCurrentUser(userDetails.getUsername());
        AuthDto.UserProfile profile = new AuthDto.UserProfile();
        profile.setId(user.getId().toString());
        profile.setFullName(user.getFullName());
        profile.setEmail(user.getEmail());
        profile.setPhone(user.getPhone());
        profile.setRegion(user.getRegion());
        profile.setReferralCode(user.getReferralCode());
        profile.setWalletBalance(user.getWalletBalance());
        profile.setAffiliateBalance(user.getAffiliateBalance());
        profile.setQualifyingReferrals(user.getQualifyingReferrals());
        profile.setRole(user.getRole().name());
        return ResponseEntity.ok(profile);
    }

    private void setRefreshCookie(HttpServletResponse response, AuthDto.AuthResponse auth) {
        // Refresh token would be generated separately; placeholder
    }

    private String extractRefreshCookie(HttpServletRequest request) {
        if (request.getCookies() == null) throw new RuntimeException("No refresh token");
        for (Cookie c : request.getCookies()) {
            if ("refreshToken".equals(c.getName())) return c.getValue();
        }
        throw new RuntimeException("Refresh token not found");
    }
}
