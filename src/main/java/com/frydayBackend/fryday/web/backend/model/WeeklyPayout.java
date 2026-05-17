package com.frydayBackend.fryday.web.backend.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "weekly_payouts")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class WeeklyPayout {

    @Id
    @GeneratedValue
    @UuidGenerator
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "share_id", nullable = false)
    private UUID shareId;

    @Column(name = "amount_ghs", nullable = false, precision = 10, scale = 2)
    private BigDecimal amountGhs;

    @Column(name = "paid_at")
    @Builder.Default
    private LocalDateTime paidAt = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private Status status = Status.PAID;

    public enum Status {
        PENDING, PAID, FAILED
    }
}