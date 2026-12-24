package com.warranty.notification_service.service;

import com.warranty.contracts.domain.NotificationLog;
import com.warranty.contracts.domain.NotificationTemplate;
import com.warranty.notification_service.persistence.NotificationLogEntity;
import com.warranty.notification_service.persistence.NotificationTemplateEntity;

public final class NotificationMapper {
    private NotificationMapper() {
    }

    public static NotificationTemplate toDto(NotificationTemplateEntity entity) {
        NotificationTemplate dto = new NotificationTemplate(entity.getEventType(), entity.getChannel(),
                entity.getSubject(), entity.getBodyTemplate());
        dto.setId(entity.getId());
        dto.setActive(entity.isActive());
        return dto;
    }

    public static NotificationLog toDto(NotificationLogEntity entity) {
        NotificationLog dto = new NotificationLog();
        dto.setId(entity.getId());
        dto.setClaimId(entity.getClaimId());
        dto.setChannel(entity.getChannel());
        dto.setRecipient(entity.getRecipient());
        dto.setStatus(entity.getStatus());
        dto.setSentAt(entity.getSentAt());
        dto.setMessage(entity.getMessage());
        dto.setAttempts(entity.getAttempts());
        return dto;
    }
}
