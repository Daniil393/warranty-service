package com.warranty.notification_service.repository;

import com.warranty.contracts.domain.NotificationStatus;
import com.warranty.notification_service.persistence.NotificationLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface NotificationLogRepository extends JpaRepository<NotificationLogEntity, UUID> {
    List<NotificationLogEntity> findByClaimIdOrderBySentAtDesc(UUID claimId);
    List<NotificationLogEntity> findTop100ByOrderBySentAtDesc();
    List<NotificationLogEntity> findByStatusAndAttemptsLessThanAndNextRetryAtBefore(
            NotificationStatus status, int attempts, LocalDateTime time);
    void deleteByClaimId(UUID claimId);
}
