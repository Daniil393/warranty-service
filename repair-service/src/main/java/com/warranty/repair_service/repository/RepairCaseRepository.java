package com.warranty.repair_service.repository;

import com.warranty.repair_service.persistence.RepairCaseEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RepairCaseRepository extends JpaRepository<RepairCaseEntity, UUID> {
    List<RepairCaseEntity> findAllByOrderByStartedAtDesc();
    List<RepairCaseEntity> findByEngineerIdOrderByStartedAtDesc(UUID engineerId);
    Optional<RepairCaseEntity> findByClaimId(UUID claimId);
    boolean existsByEngineerId(UUID engineerId);
}
