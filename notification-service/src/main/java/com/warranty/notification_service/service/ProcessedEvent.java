package com.warranty.notification_service.service;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "notification_inbox")
class ProcessedEvent {
    @Id
    String token;

    protected ProcessedEvent() {}
}
