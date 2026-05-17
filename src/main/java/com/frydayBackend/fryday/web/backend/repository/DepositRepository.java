package com.frydayBackend.fryday.web.backend.repository;

import com.frydayBackend.fryday.web.backend.model.Deposit;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DepositRepository extends JpaRepository<Deposit, UUID> {
    Optional<Deposit> findByPaystackRef(String paystackRef);
    boolean existsByPaystackRef(String paystackRef);
    List<Deposit> findByStatusAndCreatedAtBefore(Deposit.Status status, LocalDateTime cutoff);
}
