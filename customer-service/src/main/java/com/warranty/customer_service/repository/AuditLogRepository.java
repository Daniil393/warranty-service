package com.warranty.customer_service.repository;

import com.warranty.customer_service.persistence.AuditLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLogEntity, UUID> {
    List<AuditLogEntity> findTop300ByOrderByCreatedAtDesc();
    void deleteByCreatedAtBefore(LocalDateTime cutoff);
}
