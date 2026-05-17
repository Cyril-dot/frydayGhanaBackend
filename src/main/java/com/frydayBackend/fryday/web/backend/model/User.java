package com.frydayBackend.fryday.web.backend.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "users")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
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

    @Column(name = "affiliate_balance", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal affiliateBalance = BigDecimal.ZERO;

    @Column(name = "qualifying_referrals")
    @Builder.Default
    private Integer qualifyingReferrals = 0;

    @Column(name = "wallet_balance", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal walletBalance = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private Role role = Role.USER;

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "created_at", updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    public enum Role {
        USER, ADMIN
    }
}