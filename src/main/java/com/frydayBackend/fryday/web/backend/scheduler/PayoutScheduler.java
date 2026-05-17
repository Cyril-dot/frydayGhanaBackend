package com.frydayBackend.fryday.web.backend.scheduler;


import com.frydayBackend.fryday.web.backend.service.DepositService;
import com.frydayBackend.fryday.web.backend.service.PayoutService;
import com.frydayBackend.fryday.web.backend.service.ReferralService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PayoutScheduler {

    private final PayoutService payoutService;
    private final ReferralService referralService;
    private final DepositService depositService;

    // Every Friday at 08:00
    @Scheduled(cron = "0 0 8 * * FRI")
    public void runFridayPayout() {
        log.info("Running Friday payout job");
        payoutService.runFridayPayout();
    }

    // Every Friday at 08:05 (5 minutes after payout)
    @Scheduled(cron = "0 5 8 * * FRI")
    public void sendPayoutMessages() {
        log.info("Sending Friday payout messages");
        payoutService.sendPayoutMessages();
    }

    // Every hour — referral qualification sweep
    @Scheduled(cron = "0 0 * * * *")
    public void qualifyReferrals() {
        log.info("Running referral qualification sweep");
        referralService.qualifyPendingReferrals();
    }

    // Every 10 minutes — retry stale pending deposits
    @Scheduled(cron = "0 */10 * * * *")
    public void retryPendingDeposits() {
        log.info("Retrying stale pending deposits");
        depositService.retryPendingDeposits();
    }
}
