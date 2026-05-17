package com.frydayBackend.fryday.web.backend.controller;

import com.frydayBackend.fryday.web.backend.dto.AppDto;
import com.frydayBackend.fryday.web.backend.model.User;
import com.frydayBackend.fryday.web.backend.repository.UserRepository;
import com.frydayBackend.fryday.web.backend.service.ReferralService;
import com.frydayBackend.fryday.web.backend.service.WithdrawalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ReferralController {

    private final ReferralService referralService;
    private final WithdrawalService withdrawalService;
    private final UserRepository userRepository;

    @GetMapping("/referrals")
    public ResponseEntity<List<AppDto.ReferralResponse>> getReferrals(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(referralService.getReferrals(resolve(userDetails)));
    }

    @GetMapping("/referrals/link")
    public ResponseEntity<Map<String, String>> getLink(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(Map.of("link", referralService.getReferralLink(resolve(userDetails))));
    }

    @GetMapping("/affiliate/balance")
    public ResponseEntity<AppDto.AffiliateBalanceResponse> affiliateBalance(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(referralService.getAffiliateBalance(resolve(userDetails)));
    }

    @PostMapping("/affiliate/withdraw")
    public ResponseEntity<AppDto.WithdrawalResponse> withdraw(
            @Valid @RequestBody AppDto.AffiliateWithdrawRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.status(201)
                .body(withdrawalService.requestWithdrawal(resolve(userDetails), request.getAmount()));
    }

    private UUID resolve(UserDetails ud) {
        return userRepository.findByEmail(ud.getUsername()).map(User::getId).orElseThrow();
    }
}
