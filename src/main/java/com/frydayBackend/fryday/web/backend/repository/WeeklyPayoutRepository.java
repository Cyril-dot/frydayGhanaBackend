package com.frydayBackend.fryday.web.backend.repository;

import com.frydayBackend.fryday.web.backend.model.WeeklyPayout;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.UUID;

public interface WeeklyPayoutRepository extends JpaRepository<WeeklyPayout, UUID> {
    Page<WeeklyPayout> findByUserIdOrderByPaidAtDesc(UUID userId, Pageable pageable);
    boolean existsByShareIdAndPaidAtBetween(UUID shareId, LocalDateTime start, LocalDateTime end);
}
