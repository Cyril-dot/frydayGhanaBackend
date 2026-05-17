package com.frydayBackend.fryday.web.backend.controller;


import com.frydayBackend.fryday.web.backend.dto.AppDto;
import com.frydayBackend.fryday.web.backend.model.User;
import com.frydayBackend.fryday.web.backend.repository.UserRepository;
import com.frydayBackend.fryday.web.backend.service.WithdrawalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/withdrawals")
@RequiredArgsConstructor
public class WithdrawalController {

    private final WithdrawalService withdrawalService;
    private final UserRepository userRepository;

    @GetMapping
    public ResponseEntity<List<AppDto.WithdrawalResponse>> list(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(withdrawalService.getWithdrawals(resolve(userDetails)));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AppDto.WithdrawalResponse> process(
            @PathVariable UUID id,
            @Valid @RequestBody AppDto.WithdrawalAdminRequest request) {
        return ResponseEntity.ok(withdrawalService.adminProcess(id, request));
    }

    private UUID resolve(UserDetails ud) {
        return userRepository.findByEmail(ud.getUsername()).map(User::getId).orElseThrow();
    }
}
