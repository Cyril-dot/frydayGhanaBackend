package com.frydayBackend.fryday.web.backend.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "shares")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Share {

    @Id
    @GeneratedValue
    @UuidGenerator
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "share_pct", nullable = false, precision = 5, scale = 2)
    private BigDecimal sharePct;

    @Column(name = "purchase_price_ghs", nullable = false, precision = 10, scale = 2)
    private BigDecimal purchasePriceGhs;

    @Column(name = "current_price_ghs", nullable = false, precision = 10, scale = 2)
    private BigDecimal currentPriceGhs;

    @Column(name = "weekly_earning_ghs", nullable = false, precision = 10, scale = 2)
    private BigDecimal weeklyEarningGhs;

    @Column(name = "purchased_at", updatable = false)
    @Builder.Default
    private LocalDateTime purchasedAt = LocalDateTime.now();

    @Column(name = "is_active")
    @Builder.Default
    private Boolean isActive = true;
}