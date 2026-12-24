package com.warranty.claims_service.repository;

import com.warranty.claims_service.persistence.ClaimEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ClaimRepository extends JpaRepository<ClaimEntity, UUID> {
    List<ClaimEntity> findAllByOrderByCreatedAtDesc();
    boolean existsByProductId(UUID productId);
}
