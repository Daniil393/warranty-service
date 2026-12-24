package com.warranty.claims_service.repository;

import com.warranty.claims_service.persistence.ClaimStatusLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ClaimStatusLogRepository extends JpaRepository<ClaimStatusLogEntity, UUID> {
    List<ClaimStatusLogEntity> findByClaimIdOrderByChangedAtAsc(UUID claimId);
    interface Latest {
        UUID getClaimId();
        java.time.LocalDateTime getChangedAt();
    }

    @org.springframework.data.jpa.repository.Query("select l.claim.id as claimId, max(l.changedAt) as changedAt " +
            "from ClaimStatusLogEntity l where l.claim.id in ?1 group by l.claim.id")
    List<Latest> latestChanges(List<UUID> ids);

    void deleteByClaimId(UUID claimId);
}
