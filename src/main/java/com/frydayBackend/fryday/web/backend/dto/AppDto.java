package com.frydayBackend.fryday.web.backend.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class AppDto {

    // ── Deposit ──────────────────────────────────
    @Data
    public static class DepositInitiateRequest {
        @NotNull @DecimalMin("200.00")
        private BigDecimal amountGhs;
    }

    @Data
    public static class DepositInitiateResponse {
        private String authorizationUrl;
        private String reference;
    }

    @Data
    public static class DepositVerifyRequest {
        @NotBlank
        private String reference;
    }

    // ── Share ─────────────────────────────────────
    @Data
    public static class ShareBuyRequest {
        @NotNull @DecimalMin("50.00")
        private BigDecimal purchasePriceGhs;
    }

    @Data
    public static class ShareResponse {
        private UUID id;
        private BigDecimal sharePct;
        private BigDecimal purchasePriceGhs;
        private BigDecimal currentPriceGhs;     // live fluctuating price
        private BigDecimal weeklyEarningGhs;    // fluctuates with price
        private LocalDateTime purchasedAt;
        private Boolean isActive;
    }

    // ── Payout ────────────────────────────────────
    @Data
    public static class PayoutResponse {
        private UUID id;
        private UUID shareId;
        private BigDecimal amountGhs;
        private LocalDateTime paidAt;
        private String status;
    }

    @Data
    public static class NextPayoutResponse {
        private BigDecimal estimatedAmountGhs;
        private String nextFriday;
    }

    // ── Referral ──────────────────────────────────
    @Data
    public static class ReferralResponse {
        private UUID id;
        private String referredUserMasked;
        private String status;
        private BigDecimal depositAmount;
        private LocalDateTime qualifiedAt;
    }

    @Data
    public static class AffiliateBalanceResponse {
        private BigDecimal affiliateBalance;
        private int qualifyingReferrals;
    }

    @Data
    public static class AffiliateWithdrawRequest {
        @NotNull @DecimalMin("1000.00")
        private BigDecimal amount;
    }

    // ── Message ───────────────────────────────────
    @Data
    public static class MessageResponse {
        private UUID id;
        private String title;
        private String body;
        private String type;
        private Boolean isRead;
        private LocalDateTime createdAt;
    }

    // ── Withdrawal ────────────────────────────────
    @Data
    public static class WithdrawalResponse {
        private UUID id;
        private BigDecimal amount;
        private String source;
        private String status;
        private LocalDateTime requestedAt;
        private LocalDateTime processedAt;
        private String adminNote;
    }

    @Data
    public static class WithdrawalAdminRequest {
        @NotBlank
        private String status; // APPROVED or REJECTED
        private String adminNote;
    }

    // ── Wallet ────────────────────────────────────
    @Data
    public static class WalletResponse {
        private BigDecimal walletBalance;
    }
}