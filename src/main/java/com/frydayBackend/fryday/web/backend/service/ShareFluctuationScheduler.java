package com.frydayBackend.fryday.web.backend.service;

import com.frydayBackend.fryday.web.backend.model.Share;
import com.frydayBackend.fryday.web.backend.repository.ShareRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Random;

@Component
@RequiredArgsConstructor
@Slf4j
public class ShareFluctuationScheduler {

    private final ShareRepository shareRepository;
    private final TaskScheduler taskScheduler;
    private final Random random = new Random();

    private static final long MIN_DELAY_MS = 10 * 60 * 1000L; // 10 minutes
    private static final long MAX_DELAY_MS = 30 * 60 * 1000L; // 30 minutes

    /**
     * Kicks off the first run 10–30 min after app startup,
     * then reschedules itself randomly after each run.
     */
    @Scheduled(initialDelayString = "#{T(java.util.concurrent.ThreadLocalRandom).current().nextLong(600000, 1800001)}", fixedDelay = Long.MAX_VALUE)
    public void scheduleFirstRun() {
        runAndReschedule();
    }

    private void runAndReschedule() {
        fluctuateSharePrices();

        long delayMs = MIN_DELAY_MS + (long)(random.nextDouble() * (MAX_DELAY_MS - MIN_DELAY_MS));
        log.info("[FLUCTUATION] Next price fluctuation in {} minutes",
                String.format("%.1f", delayMs / 60000.0));

        taskScheduler.schedule(this::runAndReschedule, Instant.now().plusMillis(delayMs));
    }

    @Transactional
    public void fluctuateSharePrices() {
        List<Share> activeShares = shareRepository.findAllByIsActiveTrue();

        if (activeShares.isEmpty()) {
            log.info("[FLUCTUATION] No active shares to fluctuate.");
            return;
        }

        for (Share share : activeShares) {
            BigDecimal currentPrice  = share.getCurrentPriceGhs();
            BigDecimal purchasePrice = share.getPurchasePriceGhs();

            // Random % change between -5% and +5%
            double changePct = (random.nextDouble() * 10.0) - 5.0;
            BigDecimal multiplier = BigDecimal.valueOf(1 + changePct / 100.0);
            BigDecimal newPrice = currentPrice.multiply(multiplier).setScale(2, RoundingMode.HALF_UP);

            // Floor: never drop below 80% of purchase price
            BigDecimal floor   = purchasePrice.multiply(BigDecimal.valueOf(0.80)).setScale(2, RoundingMode.HALF_UP);
            // Ceiling: never exceed 150% of purchase price
            BigDecimal ceiling = purchasePrice.multiply(BigDecimal.valueOf(1.50)).setScale(2, RoundingMode.HALF_UP);

            newPrice = newPrice.max(floor).min(ceiling);

            // Recalculate weekly earning proportionally to price movement
            BigDecimal ratio          = newPrice.divide(purchasePrice, 10, RoundingMode.HALF_UP);
            BigDecimal baseEarning    = getBaseWeeklyEarning(purchasePrice);
            BigDecimal newWeeklyEarning = baseEarning.multiply(ratio).setScale(2, RoundingMode.HALF_UP);

            share.setCurrentPriceGhs(newPrice);
            share.setWeeklyEarningGhs(newWeeklyEarning);

            log.info("[FLUCTUATION] Share {} | GH₵ {} → GH₵ {} ({}{} %) | Weekly: GH₵ {}",
                    share.getId(), currentPrice, newPrice,
                    changePct >= 0 ? "+" : "", String.format("%.2f", changePct),
                    newWeeklyEarning);
        }

        shareRepository.saveAll(activeShares);
        log.info("[FLUCTUATION] Updated {} active share(s).", activeShares.size());
    }

    private BigDecimal getBaseWeeklyEarning(BigDecimal purchasePrice) {
        int price = purchasePrice.intValue();
        return switch (price) {
            case 100 -> new BigDecimal("40");
            case 300 -> new BigDecimal("120");
            case 400 -> new BigDecimal("160");
            default  -> new BigDecimal("20"); // covers GH₵50 and any other value
        };
    }
}