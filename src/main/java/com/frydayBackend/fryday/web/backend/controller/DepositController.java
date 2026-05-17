package com.frydayBackend.fryday.web.backend.controller;

import com.frydayBackend.fryday.web.backend.dto.AppDto;
import com.frydayBackend.fryday.web.backend.model.User;
import com.frydayBackend.fryday.web.backend.repository.UserRepository;
import com.frydayBackend.fryday.web.backend.service.DepositService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/deposits")
@RequiredArgsConstructor
public class DepositController {

    private final DepositService depositService;
    private final UserRepository userRepository;

    @PostMapping("/initiate")
    public ResponseEntity<AppDto.DepositInitiateResponse> initiate(
            @Valid @RequestBody AppDto.DepositInitiateRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        UUID userId = resolveUserId(userDetails);
        return ResponseEntity.ok(depositService.initiate(userId, request.getAmountGhs()));
    }

    @PostMapping("/verify")
    public ResponseEntity<AppDto.WalletResponse> verify(
            @Valid @RequestBody AppDto.DepositVerifyRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        UUID userId = resolveUserId(userDetails);
        return ResponseEntity.ok(depositService.verify(userId, request.getReference()));
    }

    @PostMapping("/webhook")
    public ResponseEntity<Void> webhook(
            @RequestHeader("X-Paystack-Signature") String signature,
            @RequestBody String payload) {
        depositService.handleWebhook(signature, payload);
        return ResponseEntity.ok().build();
    }

    private UUID resolveUserId(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
                .map(User::getId).orElseThrow();
    }
}
