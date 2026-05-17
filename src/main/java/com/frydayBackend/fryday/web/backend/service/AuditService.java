package com.frydayBackend.fryday.web.backend.service;

import com.frydayBackend.fryday.web.backend.model.AuditLog;
import com.frydayBackend.fryday.web.backend.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public void logWalletChange(UUID userId, BigDecimal oldBalance, BigDecimal newBalance, String reason) {
        AuditLog log = AuditLog.builder()
                .userId(userId)
                .oldBalance(oldBalance)
                .newBalance(newBalance)
                .delta(newBalance.subtract(oldBalance))
                .reason(reason)
                .build();
        auditLogRepository.save(log);
    }
}
