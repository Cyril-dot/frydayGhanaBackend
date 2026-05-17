package com.frydayBackend.fryday.web.backend.repository;

import com.frydayBackend.fryday.web.backend.model.Share;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ShareRepository extends JpaRepository<Share, UUID> {
    List<Share> findByUserIdAndIsActiveTrue(UUID userId);
    List<Share> findAllByIsActiveTrue();
}