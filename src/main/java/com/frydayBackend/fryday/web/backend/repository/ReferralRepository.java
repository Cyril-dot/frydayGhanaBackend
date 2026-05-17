package com.frydayBackend.fryday.web.backend.repository;

import com.frydayBackend.fryday.web.backend.model.Referral;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReferralRepository extends JpaRepository<Referral, UUID> {
    List<Referral> findByReferrerId(UUID referrerId);
    List<Referral> findByStatus(Referral.Status status);
    Optional<Referral> findByReferredId(UUID referredId);
}
