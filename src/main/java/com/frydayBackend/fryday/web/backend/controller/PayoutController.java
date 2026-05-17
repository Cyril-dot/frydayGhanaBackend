package com.frydayBackend.fryday.web.backend.controller;


import com.frydayBackend.fryday.web.backend.dto.AppDto;
import com.frydayBackend.fryday.web.backend.model.User;
import com.frydayBackend.fryday.web.backend.repository.UserRepository;
import com.frydayBackend.fryday.web.backend.service.PayoutService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payouts")
@RequiredArgsConstructor
public class PayoutController {

    private final PayoutService payoutService;
    private final UserRepository userRepository;

    @GetMapping
    public ResponseEntity<Page<AppDto.PayoutResponse>> list(
            @RequestParam(defaultValue = "0") int page,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(payoutService.getPayouts(resolve(userDetails), page));
    }

    @GetMapping("/next")
    public ResponseEntity<AppDto.NextPayoutResponse> next(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(payoutService.getNextPayout(resolve(userDetails)));
    }

    @PostMapping("/run")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> run() {
        payoutService.runFridayPayout();
        return ResponseEntity.ok().build();
    }

    private UUID resolve(UserDetails ud) {
        return userRepository.findByEmail(ud.getUsername()).map(User::getId).orElseThrow();
    }
}
