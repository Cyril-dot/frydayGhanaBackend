package com.frydayBackend.fryday.web.backend.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "users")
@Getter @Setter @NoArgsConstructor @Builder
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

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "referral_code", nullable = false, unique = true, length = 12)
    private String referralCode;

    @Column(name = "referred_by")
    private UUID referredBy;

    @Column(name = "wallet_balance", nullable = false, precision = 12, scale = 2, columnDefinition = "NUMERIC(12,2) DEFAULT 0.00")
    @Builder.Default
    private BigDecimal walletBalance = BigDecimal.ZERO;

    @Column(name = "affiliate_balance", nullable = false, precision = 12, scale = 2, columnDefinition = "NUMERIC(12,2) DEFAULT 0.00")
    @Builder.Default
    private BigDecimal affiliateBalance = BigDecimal.ZERO;

    @Column(name = "qualifying_referrals", nullable = false, columnDefinition = "INTEGER DEFAULT 0")
    @Builder.Default
    private Integer qualifyingReferrals = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "VARCHAR(10) DEFAULT 'USER'")
    @Builder.Default
    private Role role = Role.USER;

    @Column(name = "is_active", nullable = false, columnDefinition = "BOOLEAN DEFAULT TRUE")
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "created_at", updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @AllArgsConstructor(access = AccessLevel.PACKAGE)
    public enum Role {
        USER, ADMIN
    }
}