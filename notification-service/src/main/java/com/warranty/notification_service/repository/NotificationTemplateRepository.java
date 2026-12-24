package com.warranty.notification_service.repository;

import com.warranty.contracts.domain.NotificationChannel;
import com.warranty.notification_service.persistence.NotificationTemplateEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplateEntity, UUID> {
    List<NotificationTemplateEntity> findAllByOrderByEventTypeAscChannelAsc();
    List<NotificationTemplateEntity> findByEventTypeAndActiveTrue(String eventType);
    Optional<NotificationTemplateEntity> findByEventTypeIgnoreCaseAndChannel(String eventType, NotificationChannel channel);
}
