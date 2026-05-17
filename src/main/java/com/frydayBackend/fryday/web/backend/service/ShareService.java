package com.frydayBackend.fryday.web.backend.service;

import com.frydayBackend.fryday.web.backend.dto.AppDto;
import com.frydayBackend.fryday.web.backend.exception.BusinessException;
import com.frydayBackend.fryday.web.backend.exception.ResourceNotFoundException;
import com.frydayBackend.fryday.web.backend.model.Share;
import com.frydayBackend.fryday.web.backend.model.User;
import com.frydayBackend.fryday.web.backend.repository.ShareRepository;
import com.frydayBackend.fryday.web.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShareService {

    private final ShareRepository shareRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    // Tier mapping: price -> (sharePct, weeklyEarning)
    private static final Map<BigDecimal, BigDecimal[]> TIERS = new LinkedHashMap<>() {{
        put(new BigDecimal("50"),  new BigDecimal[]{new BigDecimal("0.10"), new BigDecimal("20")});
        put(new BigDecimal("100"), new BigDecimal[]{new BigDecimal("0.20"), new BigDecimal("40")});
        put(new BigDecimal("300"), new BigDecimal[]{new BigDecimal("0.60"), new BigDecimal("120")});
        put(new BigDecimal("400"), new BigDecimal[]{new BigDecimal("0.80"), new BigDecimal("160")});
    }};

    @Transactional
    public AppDto.ShareResponse buyShare(UUID userId, BigDecimal purchasePriceGhs) {
        log.info("[SHARE] Buy share request — userId: {}, purchasePriceGhs: {}", userId, purchasePriceGhs);

        BigDecimal[] tier = TIERS.entrySet().stream()
                .filter(e -> e.getKey().compareTo(purchasePriceGhs) == 0)
                .map(Map.Entry::getValue)
                .findFirst()
                .orElseThrow(() -> {
                    log.warn("[SHARE] Invalid share price requested — userId: {}, price: {}", userId, purchasePriceGhs);
                    return new BusinessException("Invalid share price. Valid values: GH₵ 50, 100, 300, 400");
                });

        log.debug("[SHARE] Tier matched — sharePct: {}, weeklyEarning: {}", tier[0], tier[1]);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> {
                    log.error("[SHARE] User not found — userId: {}", userId);
                    return new ResourceNotFoundException("User not found");
                });

        if (user.getWalletBalance().compareTo(purchasePriceGhs) < 0) {
            log.warn("[SHARE] Insufficient wallet balance — userId: {}, walletBalance: {}, required: {}",
                    userId, user.getWalletBalance(), purchasePriceGhs);
            throw new BusinessException("Insufficient wallet balance");
        }

        BigDecimal old = user.getWalletBalance();
        user.setWalletBalance(old.subtract(purchasePriceGhs));
        userRepository.save(user);

        log.info("[SHARE] Wallet debited — userId: {}, oldBalance: {}, newBalance: {}, amount: {}",
                userId, old, user.getWalletBalance(), purchasePriceGhs);

        auditService.logWalletChange(userId, old, user.getWalletBalance(),
                "Share purchase: GH₵ " + purchasePriceGhs);

        Share share = shareRepository.save(Share.builder()
                .userId(userId)
                .sharePct(tier[0])
                .purchasePriceGhs(purchasePriceGhs)
                .currentPriceGhs(purchasePriceGhs)
                .weeklyEarningGhs(tier[1])
                .build());

        log.info("[SHARE] Share purchased successfully — shareId: {}, userId: {}, sharePct: {}, weeklyEarningGhs: {}",
                share.getId(), userId, share.getSharePct(), share.getWeeklyEarningGhs());

        return toResponse(share);
    }

    public List<AppDto.ShareResponse> getUserShares(UUID userId) {
        log.debug("[SHARE] Fetching active shares — userId: {}", userId);

        List<AppDto.ShareResponse> shares = shareRepository.findByUserIdAndIsActiveTrue(userId).stream()
                .map(this::toResponse).toList();

        log.info("[SHARE] Retrieved {} active share(s) — userId: {}", shares.size(), userId);
        return shares;
    }

    public AppDto.ShareResponse getShare(UUID shareId, UUID userId) {
        log.debug("[SHARE] Fetching share — shareId: {}, userId: {}", shareId, userId);

        Share share = shareRepository.findById(shareId)
                .filter(s -> s.getUserId().equals(userId))
                .orElseThrow(() -> {
                    log.warn("[SHARE] Share not found or does not belong to user — shareId: {}, userId: {}",
                            shareId, userId);
                    return new ResourceNotFoundException("Share not found");
                });

        log.debug("[SHARE] Share found — shareId: {}, sharePct: {}, currentPriceGhs: {}",
                share.getId(), share.getSharePct(), share.getCurrentPriceGhs());

        return toResponse(share);
    }

    private AppDto.ShareResponse toResponse(Share s) {
        AppDto.ShareResponse r = new AppDto.ShareResponse();
        r.setId(s.getId());
        r.setSharePct(s.getSharePct());
        r.setPurchasePriceGhs(s.getPurchasePriceGhs());
        r.setCurrentPriceGhs(s.getCurrentPriceGhs());
        r.setWeeklyEarningGhs(s.getWeeklyEarningGhs());
        r.setPurchasedAt(s.getPurchasedAt());
        r.setIsActive(s.getIsActive());
        return r;
    }
}