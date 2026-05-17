package com.frydayBackend.fryday.web.backend.service;

import com.frydayBackend.fryday.web.backend.dto.AuthDto;
import com.frydayBackend.fryday.web.backend.exception.BusinessException;
import com.frydayBackend.fryday.web.backend.model.User;
import com.frydayBackend.fryday.web.backend.repository.UserRepository;
import com.frydayBackend.fryday.web.backend.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public AuthDto.AuthResponse register(AuthDto.RegisterRequest req) {
        log.info("[AUTH] Register attempt for email: {}", req.getEmail());

        if (userRepository.existsByEmail(req.getEmail().toLowerCase())) {
            log.warn("[AUTH] Registration failed — email already registered: {}", req.getEmail());
            throw new BusinessException("Email already registered");
        }

        User.UserBuilder builder = User.builder()
                .fullName(req.getFullName())
                .email(req.getEmail().toLowerCase())
                .passwordHash(passwordEncoder.encode(req.getPassword()))
                .phone(req.getPhone())
                .region(req.getRegion())
                .referralCode(generateReferralCode());

        if (req.getReferralCode() != null && !req.getReferralCode().isBlank()) {
            log.debug("[AUTH] Looking up referral code: {}", req.getReferralCode());
            userRepository.findByReferralCode(req.getReferralCode())
                    .ifPresentOrElse(
                            referrer -> {
                                log.info("[AUTH] Valid referral code — referred by userId: {}", referrer.getId());
                                builder.referredBy(referrer.getId());
                            },
                            () -> log.warn("[AUTH] Referral code not found: {}", req.getReferralCode())
                    );
        }

        User saved = userRepository.save(builder.build());
        log.info("[AUTH] New user registered successfully — userId: {}, email: {}", saved.getId(), saved.getEmail());

        return buildAuthResponse(saved);
    }

    public AuthDto.AuthResponse login(AuthDto.LoginRequest req) {
        log.info("[AUTH] Login attempt for email: {}", req.getEmail());

        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(req.getEmail().toLowerCase(), req.getPassword())
            );

            User user = userRepository.findByEmail(auth.getName())
                    .orElseThrow(() -> {
                        log.error("[AUTH] Authenticated principal not found in DB: {}", auth.getName());
                        return new BusinessException("User not found");
                    });

            log.info("[AUTH] Login successful — userId: {}, email: {}", user.getId(), user.getEmail());
            return buildAuthResponse(user);

        } catch (BadCredentialsException e) {
            log.warn("[AUTH] Login failed — bad credentials for email: {}", req.getEmail());
            throw e;
        } catch (DisabledException e) {
            log.warn("[AUTH] Login failed — account disabled for email: {}", req.getEmail());
            throw e;
        } catch (LockedException e) {
            log.warn("[AUTH] Login failed — account locked for email: {}", req.getEmail());
            throw e;
        }
    }

    public AuthDto.AuthResponse refreshToken(String refreshToken) {
        log.debug("[AUTH] Refresh token request received");

        if (!jwtUtil.validateRefreshToken(refreshToken)) {
            log.warn("[AUTH] Refresh token validation failed — token invalid or expired");
            throw new BusinessException("Invalid or expired refresh token");
        }

        String email = jwtUtil.extractUsernameFromRefresh(refreshToken);
        log.debug("[AUTH] Refresh token valid for email: {}", email);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> {
                    log.error("[AUTH] Refresh token owner not found in DB: {}", email);
                    return new BusinessException("User not found");
                });

        log.info("[AUTH] Token refreshed successfully — userId: {}, email: {}", user.getId(), user.getEmail());
        return buildAuthResponse(user);
    }

    public User getCurrentUser(String email) {
        log.debug("[AUTH] Fetching current user for email: {}", email);
        return userRepository.findByEmail(email)
                .orElseThrow(() -> {
                    log.error("[AUTH] getCurrentUser — user not found for email: {}", email);
                    return new BusinessException("User not found");
                });
    }

    private AuthDto.AuthResponse buildAuthResponse(User user) {
        log.debug("[AUTH] Building auth response for userId: {}", user.getId());

        AuthDto.AuthResponse response = new AuthDto.AuthResponse();
        response.setAccessToken(jwtUtil.generateAccessToken(user.getEmail()));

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
        response.setUser(profile);

        return response;
    }

    private String generateReferralCode() {
        SecureRandom rng = new SecureRandom();
        byte[] bytes = new byte[6];
        rng.nextBytes(bytes);
        String code = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes).substring(0, 8).toUpperCase();
        log.debug("[AUTH] Generated referral code: {}", code);
        return code;
    }
}