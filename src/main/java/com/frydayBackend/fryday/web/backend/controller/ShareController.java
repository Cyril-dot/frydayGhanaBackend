package com.frydayBackend.fryday.web.backend.controller;

import com.frydayBackend.fryday.web.backend.dto.AppDto;
import com.frydayBackend.fryday.web.backend.model.User;
import com.frydayBackend.fryday.web.backend.repository.UserRepository;
import com.frydayBackend.fryday.web.backend.service.ShareService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/shares")
@RequiredArgsConstructor
public class ShareController {

    private final ShareService shareService;
    private final UserRepository userRepository;

    @PostMapping("/buy")
    public ResponseEntity<AppDto.ShareResponse> buy(
            @Valid @RequestBody AppDto.ShareBuyRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        UUID userId = resolve(userDetails);
        return ResponseEntity.status(201).body(shareService.buyShare(userId, request.getPurchasePriceGhs()));
    }

    @GetMapping
    public ResponseEntity<List<AppDto.ShareResponse>> list(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(shareService.getUserShares(resolve(userDetails)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AppDto.ShareResponse> get(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(shareService.getShare(id, resolve(userDetails)));
    }

    private UUID resolve(UserDetails ud) {
        return userRepository.findByEmail(ud.getUsername()).map(User::getId).orElseThrow();
    }
}
