package com.frydayBackend.fryday.web.backend.service;

import com.frydayBackend.fryday.web.backend.dto.AppDto;
import com.frydayBackend.fryday.web.backend.model.Message;
import com.frydayBackend.fryday.web.backend.model.Share;
import com.frydayBackend.fryday.web.backend.model.User;
import com.frydayBackend.fryday.web.backend.model.WeeklyPayout;
import com.frydayBackend.fryday.web.backend.repository.ShareRepository;
import com.frydayBackend.fryday.web.backend.repository.UserRepository;
import com.frydayBackend.fryday.web.backend.repository.WeeklyPayoutRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class PayoutService {

    private final ShareRepository shareRepository;
    private final WeeklyPayoutRepository weeklyPayoutRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final MessageService messageService;

    @Transactional
    public void runFridayPayout() {
        LocalDateTime weekStart = LocalDateTime.now().with(DayOfWeek.MONDAY).toLocalDate().atStartOfDay();
        LocalDateTime weekEnd   = LocalDateTime.now().with(DayOfWeek.FRIDAY).toLocalDate().atTime(23, 59, 59);

        List<Share> activeShares = shareRepository.findAllByIsActiveTrue();
        log.info("Running payout for {} active shares", activeShares.size());

        for (Share share : activeShares) {
            // Idempotency guard
            if (weeklyPayoutRepository.existsByShareIdAndPaidAtBetween(share.getId(), weekStart, weekEnd)) {
                log.warn("Payout already processed for share {} this week", share.getId());
                continue;
            }

            User user = userRepository.findById(share.getUserId()).orElse(null);
            if (user == null) continue;

            BigDecimal old = user.getWalletBalance();
            user.setWalletBalance(old.add(share.getWeeklyEarningGhs()));
            userRepository.save(user);

            weeklyPayoutRepository.save(WeeklyPayout.builder()
                    .userId(user.getId())
                    .shareId(share.getId())
                    .amountGhs(share.getWeeklyEarningGhs())
                    .status(WeeklyPayout.Status.PAID)
                    .build());

            auditService.logWalletChange(user.getId(), old, user.getWalletBalance(),
                    "Weekly payout for share " + share.getId());
        }
    }

    public void sendPayoutMessages() {
        LocalDateTime weekStart = LocalDateTime.now().with(DayOfWeek.MONDAY).toLocalDate().atStartOfDay();
        List<Share> activeShares = shareRepository.findAllByIsActiveTrue();
        for (Share share : activeShares) {
            messageService.send(share.getUserId(),
                    "Your Friday payout is here! 🎉",
                    "GH₵ " + share.getWeeklyEarningGhs() + " has been credited to your wallet.",
                    Message.Type.PAYOUT);
        }
    }

    public Page<AppDto.PayoutResponse> getPayouts(UUID userId, int page) {
        Pageable pageable = PageRequest.of(page, 20);
        return weeklyPayoutRepository.findByUserIdOrderByPaidAtDesc(userId, pageable)
                .map(p -> {
                    AppDto.PayoutResponse r = new AppDto.PayoutResponse();
                    r.setId(p.getId());
                    r.setShareId(p.getShareId());
                    r.setAmountGhs(p.getAmountGhs());
                    r.setPaidAt(p.getPaidAt());
                    r.setStatus(p.getStatus().name());
                    return r;
                });
    }

    public AppDto.NextPayoutResponse getNextPayout(UUID userId) {
        List<Share> shares = shareRepository.findByUserIdAndIsActiveTrue(userId);
        BigDecimal total = shares.stream()
                .map(Share::getWeeklyEarningGhs)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        LocalDate nextFriday = LocalDate.now();
        while (nextFriday.getDayOfWeek() != DayOfWeek.FRIDAY) nextFriday = nextFriday.plusDays(1);

        AppDto.NextPayoutResponse r = new AppDto.NextPayoutResponse();
        r.setEstimatedAmountGhs(total);
        r.setNextFriday(nextFriday.format(DateTimeFormatter.ISO_DATE));
        return r;
    }
}
