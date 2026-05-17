package com.frydayBackend.fryday.web.backend.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "audit_log")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditLog {

    @Id
    @GeneratedValue
    @UuidGenerator
    @Column(updatable = false, nullable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "old_balance", nullable = false, precision = 12, scale = 2)
    private BigDecimal oldBalance;

    @Column(name = "new_balance", nullable = false, precision = 12, scale = 2)
    private BigDecimal newBalance;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal delta;

    @Column(nullable = false, length = 200)
    private String reason;

    @Column(name = "created_at", updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}