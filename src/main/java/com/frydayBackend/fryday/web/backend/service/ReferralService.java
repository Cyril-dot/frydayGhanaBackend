package com.frydayBackend.fryday.web.backend.service;

import com.frydayBackend.fryday.web.backend.dto.AppDto;
import com.frydayBackend.fryday.web.backend.model.Message;
import com.frydayBackend.fryday.web.backend.model.Referral;
import com.frydayBackend.fryday.web.backend.model.User;
import com.frydayBackend.fryday.web.backend.repository.ReferralRepository;
import com.frydayBackend.fryday.web.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReferralService {

    private static final BigDecimal REFERRAL_BONUS = new BigDecimal("100");
    private static final BigDecimal QUALIFYING_DEPOSIT = new BigDecimal("1000");

    private final ReferralRepository referralRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final MessageService messageService;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    public void registerReferral(UUID referrerId, UUID referredId) {
        log.debug("[REFERRAL] Checking existing referral — referredId: {}", referredId);

        if (referralRepository.findByReferredId(referredId).isPresent()) {
            log.warn("[REFERRAL] Referral already exists for referredId: {} — skipping", referredId);
            return;
        }

        referralRepository.save(Referral.builder()
                .referrerId(referrerId)
                .referredId(referredId)
                .status(Referral.Status.PENDING)
                .build());

        log.info("[REFERRAL] Referral registered — referrerId: {}, referredId: {}", referrerId, referredId);
    }

    @Transactional
    public void qualifyPendingReferrals() {
        List<Referral> pending = referralRepository.findByStatus(Referral.Status.PENDING);
        log.info("[REFERRAL] Qualifying pending referrals — found: {}", pending.size());

        int qualified = 0;
        int skipped = 0;

        for (Referral referral : pending) {
            log.debug("[REFERRAL] Processing referral — id: {}, referredId: {}", referral.getId(), referral.getReferredId());

            User referred = userRepository.findById(referral.getReferredId()).orElse(null);
            if (referred == null) {
                log.warn("[REFERRAL] Referred user not found — referredId: {}, skipping", referral.getReferredId());
                skipped++;
                continue;
            }

            BigDecimal totalBalance = referred.getWalletBalance().add(referred.getAffiliateBalance());
            if (totalBalance.compareTo(QUALIFYING_DEPOSIT) < 0) {
                log.debug("[REFERRAL] Referred user has not met qualifying deposit — referredId: {}, totalBalance: {}, required: {}",
                        referred.getId(), totalBalance, QUALIFYING_DEPOSIT);
                skipped++;
                continue;
            }

            User referrer = userRepository.findById(referral.getReferrerId()).orElse(null);
            if (referrer == null) {
                log.warn("[REFERRAL] Referrer not found — referrerId: {}, skipping", referral.getReferrerId());
                skipped++;
                continue;
            }

            referral.setStatus(Referral.Status.BONUS_CREDITED);
            referral.setDepositAmount(referred.getWalletBalance());
            referral.setQualifiedAt(LocalDateTime.now());
            referral.setBonusPaid(REFERRAL_BONUS);
            referralRepository.save(referral);

            BigDecimal old = referrer.getAffiliateBalance();
            referrer.setAffiliateBalance(old.add(REFERRAL_BONUS));
            referrer.setQualifyingReferrals(referrer.getQualifyingReferrals() + 1);
            userRepository.save(referrer);

            log.info("[REFERRAL] Bonus credited — referrerId: {}, referredEmail: {}, oldAffiliateBalance: {}, newAffiliateBalance: {}, totalQualifying: {}",
                    referrer.getId(), referred.getEmail(), old, referrer.getAffiliateBalance(), referrer.getQualifyingReferrals());

            auditService.logWalletChange(referrer.getId(), old, referrer.getAffiliateBalance(),
                    "Referral bonus for " + referred.getEmail());

            messageService.send(referrer.getId(),
                    "Referral bonus credited!",
                    "GH₵ 100 has been added to your affiliate balance. " +
                            referred.getFullName().split(" ")[0] + " qualified!",
                    Message.Type.REFERRAL);

            log.debug("[REFERRAL] Notification sent to referrerId: {}", referrer.getId());
            qualified++;
        }

        log.info("[REFERRAL] Qualification run complete — qualified: {}, skipped: {}, total: {}",
                qualified, skipped, pending.size());
    }

    public List<AppDto.ReferralResponse> getReferrals(UUID userId) {
        log.debug("[REFERRAL] Fetching referrals — userId: {}", userId);

        List<AppDto.ReferralResponse> referrals = referralRepository.findByReferrerId(userId).stream().map(r -> {
            AppDto.ReferralResponse dto = new AppDto.ReferralResponse();
            dto.setId(r.getId());
            dto.setStatus(r.getStatus().name());
            dto.setDepositAmount(r.getDepositAmount());
            dto.setQualifiedAt(r.getQualifiedAt());
            userRepository.findById(r.getReferredId()).ifPresent(u -> {
                String name = u.getFullName();
                dto.setReferredUserMasked(name.substring(0, Math.min(2, name.length())) + "***");
            });
            return dto;
        }).toList();

        log.info("[REFERRAL] Retrieved {} referral(s) — userId: {}", referrals.size(), userId);
        return referrals;
    }

    public String getReferralLink(UUID userId) {
        User user = userRepository.findById(userId).orElseThrow();
        String link = frontendUrl + "/pages/register.html?ref=" + user.getReferralCode();
        log.debug("[REFERRAL] Generated referral link — userId: {}, code: {}", userId, user.getReferralCode());
        return link;
    }

    public AppDto.AffiliateBalanceResponse getAffiliateBalance(UUID userId) {
        User user = userRepository.findById(userId).orElseThrow();
        log.debug("[REFERRAL] Fetching affiliate balance — userId: {}, balance: {}, qualifyingReferrals: {}",
                userId, user.getAffiliateBalance(), user.getQualifyingReferrals());

        AppDto.AffiliateBalanceResponse r = new AppDto.AffiliateBalanceResponse();
        r.setAffiliateBalance(user.getAffiliateBalance());
        r.setQualifyingReferrals(user.getQualifyingReferrals());
        return r;
    }
}