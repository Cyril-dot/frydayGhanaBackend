package com.frydayBackend.fryday.web.backend.repository;

import com.frydayBackend.fryday.web.backend.model.Withdrawal;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface WithdrawalRepository extends JpaRepository<Withdrawal, UUID> {
    List<Withdrawal> findByUserIdOrderByRequestedAtDesc(UUID userId);
}
