package com.frydayBackend.fryday.web.backend.service;

import com.frydayBackend.fryday.web.backend.dto.AppDto;
import com.frydayBackend.fryday.web.backend.exception.BusinessException;
import com.frydayBackend.fryday.web.backend.exception.ResourceNotFoundException;
import com.frydayBackend.fryday.web.backend.model.Message;
import com.frydayBackend.fryday.web.backend.model.User;
import com.frydayBackend.fryday.web.backend.model.Withdrawal;
import com.frydayBackend.fryday.web.backend.repository.UserRepository;
import com.frydayBackend.fryday.web.backend.repository.WithdrawalRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class WithdrawalService {

    private static final int MIN_QUALIFYING_REFERRALS = 5;
    private static final BigDecimal MIN_WITHDRAWAL = new BigDecimal("1000");

    private final WithdrawalRepository withdrawalRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final MessageService messageService;

    @Transactional
    public AppDto.WithdrawalResponse requestWithdrawal(UUID userId, BigDecimal amount) {
        log.info("[WITHDRAWAL] Withdrawal request — userId: {}, amount: {}", userId, amount);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> {
                    log.error("[WITHDRAWAL] User not found — userId: {}", userId);
                    return new ResourceNotFoundException("User not found");
                });

        if (user.getQualifyingReferrals() < MIN_QUALIFYING_REFERRALS) {
            log.warn("[WITHDRAWAL] Rejected — insufficient qualifying referrals — userId: {}, referrals: {}, required: {}",
                    userId, user.getQualifyingReferrals(), MIN_QUALIFYING_REFERRALS);
            throw new BusinessException("Minimum 5 qualifying referrals required");
        }

        if (amount.compareTo(MIN_WITHDRAWAL) < 0) {
            log.warn("[WITHDRAWAL] Rejected — amount below minimum — userId: {}, requested: {}, minimum: {}",
                    userId, amount, MIN_WITHDRAWAL);
            throw new BusinessException("Minimum withdrawal is GH₵ 1,000");
        }

        if (user.getAffiliateBalance().compareTo(amount) < 0) {
            log.warn("[WITHDRAWAL] Rejected — insufficient affiliate balance — userId: {}, balance: {}, requested: {}",
                    userId, user.getAffiliateBalance(), amount);
            throw new BusinessException("Insufficient affiliate balance");
        }

        BigDecimal old = user.getAffiliateBalance();
        user.setAffiliateBalance(old.subtract(amount));
        userRepository.save(user);

        log.info("[WITHDRAWAL] Affiliate balance debited — userId: {}, oldBalance: {}, newBalance: {}, amount: {}",
                userId, old, user.getAffiliateBalance(), amount);

        auditService.logWalletChange(userId, old, user.getAffiliateBalance(),
                "Withdrawal request: GH₵ " + amount);

        Withdrawal w = withdrawalRepository.save(Withdrawal.builder()
                .userId(userId)
                .amount(amount)
                .source(Withdrawal.Source.AFFILIATE)
                .status(Withdrawal.Status.PENDING)
                .build());

        log.info("[WITHDRAWAL] Withdrawal record saved as PENDING — withdrawalId: {}, userId: {}, amount: {}",
                w.getId(), userId, amount);

        return toResponse(w);
    }

    public List<AppDto.WithdrawalResponse> getWithdrawals(UUID userId) {
        log.debug("[WITHDRAWAL] Fetching withdrawals — userId: {}", userId);

        List<AppDto.WithdrawalResponse> withdrawals = withdrawalRepository
                .findByUserIdOrderByRequestedAtDesc(userId)
                .stream().map(this::toResponse).toList();

        log.info("[WITHDRAWAL] Retrieved {} withdrawal(s) — userId: {}", withdrawals.size(), userId);
        return withdrawals;
    }

    @Transactional
    public AppDto.WithdrawalResponse adminProcess(UUID withdrawalId, AppDto.WithdrawalAdminRequest req) {
        log.info("[WITHDRAWAL] Admin processing withdrawal — withdrawalId: {}, newStatus: {}", withdrawalId, req.getStatus());

        Withdrawal w = withdrawalRepository.findById(withdrawalId)
                .orElseThrow(() -> {
                    log.warn("[WITHDRAWAL] Withdrawal not found — withdrawalId: {}", withdrawalId);
                    return new ResourceNotFoundException("Withdrawal not found");
                });

        Withdrawal.Status newStatus;
        try {
            newStatus = Withdrawal.Status.valueOf(req.getStatus().toUpperCase());
        } catch (IllegalArgumentException e) {
            log.error("[WITHDRAWAL] Invalid status value provided — withdrawalId: {}, status: {}", withdrawalId, req.getStatus());
            throw new BusinessException("Invalid withdrawal status: " + req.getStatus());
        }

        log.debug("[WITHDRAWAL] Status transition — withdrawalId: {}, userId: {}, {} -> {}",
                w.getId(), w.getUserId(), w.getStatus(), newStatus);

        w.setStatus(newStatus);
        w.setAdminNote(req.getAdminNote());
        w.setProcessedAt(LocalDateTime.now());

        if (newStatus == Withdrawal.Status.REJECTED) {
            User user = userRepository.findById(w.getUserId()).orElseThrow();
            BigDecimal old = user.getAffiliateBalance();
            user.setAffiliateBalance(old.add(w.getAmount()));
            userRepository.save(user);

            log.info("[WITHDRAWAL] Withdrawal rejected — refunding affiliate balance — userId: {}, oldBalance: {}, newBalance: {}, refundAmount: {}",
                    user.getId(), old, user.getAffiliateBalance(), w.getAmount());

            auditService.logWalletChange(user.getId(), old, user.getAffiliateBalance(),
                    "Withdrawal rejected: refund");

            messageService.send(user.getId(), "Withdrawal request rejected",
                    "Your withdrawal of GH₵ " + w.getAmount() + " was rejected. " +
                            (req.getAdminNote() != null ? "Reason: " + req.getAdminNote() : ""),
                    Message.Type.WITHDRAWAL);

            log.debug("[WITHDRAWAL] Rejection notification sent — userId: {}, adminNote: {}", user.getId(), req.getAdminNote());

        } else {
            User user = userRepository.findById(w.getUserId()).orElseThrow();

            log.info("[WITHDRAWAL] Withdrawal approved — withdrawalId: {}, userId: {}, amount: {}",
                    w.getId(), user.getId(), w.getAmount());

            messageService.send(user.getId(), "Withdrawal approved",
                    "Your withdrawal of GH₵ " + w.getAmount() + " has been approved and is being processed.",
                    Message.Type.WITHDRAWAL);

            log.debug("[WITHDRAWAL] Approval notification sent — userId: {}", user.getId());
        }

        Withdrawal saved = withdrawalRepository.save(w);
        log.info("[WITHDRAWAL] Admin processing complete — withdrawalId: {}, finalStatus: {}", saved.getId(), saved.getStatus());

        return toResponse(saved);
    }

    private AppDto.WithdrawalResponse toResponse(Withdrawal w) {
        AppDto.WithdrawalResponse r = new AppDto.WithdrawalResponse();
        r.setId(w.getId());
        r.setAmount(w.getAmount());
        r.setSource(w.getSource().name());
        r.setStatus(w.getStatus().name());
        r.setRequestedAt(w.getRequestedAt());
        r.setProcessedAt(w.getProcessedAt());
        r.setAdminNote(w.getAdminNote());
        return r;
    }
}