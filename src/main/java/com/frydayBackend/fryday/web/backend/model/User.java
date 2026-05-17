package com.frydayBackend.fryday.web.backend.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue
    @UuidGenerator
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(length = 20)
    private String phone;

    @Column(length = 50)
    private String region;

    @Column(name = "password", nullable = false)  // ← change "password_hash" to "password"
    private String passwordHash;

    @Column(name = "referral_code", nullable = false, unique = true, length = 12)
    private String referralCode;

    @Column(name = "referred_by")
    private UUID referredBy;

    @Column(name = "wallet_balance", nullable = false, precision = 12, scale = 2, columnDefinition = "NUMERIC(12,2) DEFAULT 0.00")
    private BigDecimal walletBalance;

    @Column(name = "affiliate_balance", nullable = false, precision = 12, scale = 2, columnDefinition = "NUMERIC(12,2) DEFAULT 0.00")
    private BigDecimal affiliateBalance;

    @Column(name = "qualifying_referrals", nullable = false, columnDefinition = "INTEGER DEFAULT 0")
    private Integer qualifyingReferrals;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "VARCHAR(10) DEFAULT 'USER'")
    private Role role;

    @Column(name = "is_active", nullable = false, columnDefinition = "BOOLEAN DEFAULT TRUE")
    private Boolean isActive;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Builder
    public User(UUID id, String fullName, String email, String phone, String region,
                String passwordHash, String referralCode, UUID referredBy,
                BigDecimal walletBalance, BigDecimal affiliateBalance,
                Integer qualifyingReferrals, Role role, Boolean isActive,
                LocalDateTime createdAt) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.region = region;
        this.passwordHash = passwordHash;
        this.referralCode = referralCode;
        this.referredBy = referredBy;
        this.walletBalance = walletBalance != null ? walletBalance : BigDecimal.ZERO;
        this.affiliateBalance = affiliateBalance != null ? affiliateBalance : BigDecimal.ZERO;
        this.qualifyingReferrals = qualifyingReferrals != null ? qualifyingReferrals : 0;
        this.role = role != null ? role : Role.USER;
        this.isActive = isActive != null ? isActive : true;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public enum Role {
        USER, ADMIN
    }
}