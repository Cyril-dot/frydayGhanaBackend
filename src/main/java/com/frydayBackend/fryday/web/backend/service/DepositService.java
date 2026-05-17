package com.frydayBackend.fryday.web.backend.service;

import com.frydayBackend.fryday.web.backend.config.PaystackConfig;
import com.frydayBackend.fryday.web.backend.dto.AppDto;
import com.frydayBackend.fryday.web.backend.exception.BusinessException;
import com.frydayBackend.fryday.web.backend.model.Deposit;
import com.frydayBackend.fryday.web.backend.model.User;
import com.frydayBackend.fryday.web.backend.repository.DepositRepository;
import com.frydayBackend.fryday.web.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class DepositService {

    private final DepositRepository depositRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final PaystackConfig paystackConfig;
    private final RestTemplate paystackRestTemplate;

    @Transactional
    public AppDto.DepositInitiateResponse initiate(UUID userId, BigDecimal amountGhs) {
        log.info("[DEPOSIT] Initiating deposit — userId: {}, amountGhs: {}", userId, amountGhs);

        String ref = "FRY-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        log.debug("[DEPOSIT] Generated reference: {}", ref);

        Map<String, Object> body = new HashMap<>();
        body.put("email", getUserEmail(userId));
        body.put("amount", amountGhs.multiply(BigDecimal.valueOf(100)).intValue());
        body.put("reference", ref);
        body.put("currency", "GHS");

        log.debug("[DEPOSIT] Calling Paystack initialize — ref: {}, amountPesewas: {}",
                ref, amountGhs.multiply(BigDecimal.valueOf(100)).intValue());

        @SuppressWarnings("unchecked")
        Map<String, Object> paystackResponse = paystackRestTemplate.postForObject(
                paystackConfig.getBaseUrl() + "/transaction/initialize", body, Map.class);

        if (paystackResponse == null || !Boolean.TRUE.equals(paystackResponse.get("status"))) {
            log.error("[DEPOSIT] Paystack initialization failed — userId: {}, ref: {}, response: {}",
                    userId, ref, paystackResponse);
            throw new BusinessException("Failed to initialize payment with Paystack");
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) paystackResponse.get("data");

        depositRepository.save(Deposit.builder()
                .userId(userId)
                .amountGhs(amountGhs)
                .paystackRef(ref)
                .status(Deposit.Status.PENDING)
                .build());

        log.info("[DEPOSIT] Deposit record saved as PENDING — userId: {}, ref: {}", userId, ref);

        AppDto.DepositInitiateResponse response = new AppDto.DepositInitiateResponse();
        response.setAuthorizationUrl((String) data.get("authorization_url"));
        response.setReference(ref);

        log.debug("[DEPOSIT] Authorization URL returned for ref: {}", ref);
        return response;
    }

    @Transactional
    public AppDto.WalletResponse verify(UUID userId, String reference) {
        log.info("[DEPOSIT] Verifying deposit — userId: {}, ref: {}", userId, reference);

        Deposit deposit = depositRepository.findByPaystackRef(reference)
                .orElseThrow(() -> {
                    log.warn("[DEPOSIT] Deposit not found for ref: {}", reference);
                    return new BusinessException("Deposit not found");
                });

        if (!deposit.getUserId().equals(userId)) {
            log.warn("[DEPOSIT] Access denied — deposit userId: {} does not match requesting userId: {}",
                    deposit.getUserId(), userId);
            throw new BusinessException("Access denied");
        }

        if (deposit.getStatus() == Deposit.Status.CONFIRMED) {
            log.info("[DEPOSIT] Deposit already confirmed — skipping Paystack call, ref: {}", reference);
            return buildWalletResponse(userId);
        }

        log.debug("[DEPOSIT] Calling Paystack verify — ref: {}", reference);

        @SuppressWarnings("unchecked")
        Map<String, Object> paystackResponse = paystackRestTemplate.getForObject(
                paystackConfig.getBaseUrl() + "/transaction/verify/" + reference, Map.class);

        if (paystackResponse == null) {
            log.error("[DEPOSIT] Paystack verification returned null — ref: {}", reference);
            throw new BusinessException("Paystack verification failed");
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) paystackResponse.get("data");
        String paystackStatus = (String) data.get("status");

        log.info("[DEPOSIT] Paystack verification status: {} — ref: {}", paystackStatus, reference);

        if ("success".equals(paystackStatus)) {
            creditWallet(deposit);
        } else {
            log.warn("[DEPOSIT] Deposit marked FAILED — paystackStatus: {}, ref: {}", paystackStatus, reference);
            deposit.setStatus(Deposit.Status.FAILED);
            depositRepository.save(deposit);
        }

        return buildWalletResponse(userId);
    }

    @Transactional
    public void handleWebhook(String signature, String payload) {
        log.debug("[DEPOSIT] Webhook received — verifying signature");

        if (!verifyPaystackSignature(signature, payload)) {
            log.warn("[DEPOSIT] Webhook rejected — invalid signature");
            throw new BusinessException("Invalid webhook signature");
        }

        log.info("[DEPOSIT] Paystack webhook received and verified");
        // Parse and process — idempotent
        // In production, parse payload JSON properly
    }

    @Transactional
    public void retryPendingDeposits() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(30);
        List<Deposit> stale = depositRepository.findByStatusAndCreatedAtBefore(Deposit.Status.PENDING, cutoff);

        log.info("[DEPOSIT] Retrying stale pending deposits — found: {}, cutoff: {}", stale.size(), cutoff);

        for (Deposit deposit : stale) {
            log.debug("[DEPOSIT] Retrying deposit — id: {}, ref: {}", deposit.getId(), deposit.getPaystackRef());
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> paystackResponse = paystackRestTemplate.getForObject(
                        paystackConfig.getBaseUrl() + "/transaction/verify/" + deposit.getPaystackRef(), Map.class);

                if (paystackResponse != null) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> data = (Map<String, Object>) paystackResponse.get("data");
                    String status = (String) data.get("status");
                    log.debug("[DEPOSIT] Retry Paystack status: {} — depositId: {}", status, deposit.getId());

                    if ("success".equals(status)) {
                        creditWallet(deposit);
                        log.info("[DEPOSIT] Retry succeeded — depositId: {}, ref: {}",
                                deposit.getId(), deposit.getPaystackRef());
                    } else {
                        log.debug("[DEPOSIT] Retry: deposit still not successful — depositId: {}, status: {}",
                                deposit.getId(), status);
                    }
                } else {
                    log.warn("[DEPOSIT] Retry: Paystack returned null for depositId: {}", deposit.getId());
                }
            } catch (Exception e) {
                log.error("[DEPOSIT] Retry failed — depositId: {}, ref: {}, error: {}",
                        deposit.getId(), deposit.getPaystackRef(), e.getMessage(), e);
            }
        }

        log.info("[DEPOSIT] Retry run complete — processed: {} deposits", stale.size());
    }

    private void creditWallet(Deposit deposit) {
        log.debug("[DEPOSIT] Crediting wallet — depositId: {}, userId: {}, amount: {}",
                deposit.getId(), deposit.getUserId(), deposit.getAmountGhs());

        User user = userRepository.findById(deposit.getUserId())
                .orElseThrow(() -> {
                    log.error("[DEPOSIT] User not found during wallet credit — userId: {}", deposit.getUserId());
                    return new BusinessException("User not found");
                });

        BigDecimal old = user.getWalletBalance();
        user.setWalletBalance(old.add(deposit.getAmountGhs()));
        userRepository.save(user);

        deposit.setStatus(Deposit.Status.CONFIRMED);
        deposit.setDepositedAt(LocalDateTime.now());
        depositRepository.save(deposit);

        log.info("[DEPOSIT] Wallet credited — userId: {}, oldBalance: {}, newBalance: {}, ref: {}",
                user.getId(), old, user.getWalletBalance(), deposit.getPaystackRef());

        auditService.logWalletChange(user.getId(), old, user.getWalletBalance(),
                "Deposit confirmed: " + deposit.getPaystackRef());
    }

    private boolean verifyPaystackSignature(String signature, String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(paystackConfig.getSecretKey().getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            boolean valid = sb.toString().equals(signature);
            log.debug("[DEPOSIT] Signature verification result: {}", valid);
            return valid;
        } catch (Exception e) {
            log.error("[DEPOSIT] Signature verification threw exception: {}", e.getMessage(), e);
            return false;
        }
    }

    private AppDto.WalletResponse buildWalletResponse(UUID userId) {
        User user = userRepository.findById(userId).orElseThrow();
        log.debug("[DEPOSIT] Built wallet response — userId: {}, balance: {}", userId, user.getWalletBalance());
        AppDto.WalletResponse r = new AppDto.WalletResponse();
        r.setWalletBalance(user.getWalletBalance());
        return r;
    }

    private String getUserEmail(UUID userId) {
        String email = userRepository.findById(userId).map(User::getEmail).orElseThrow();
        log.debug("[DEPOSIT] Resolved email for userId: {}", userId);
        return email;
    }
}