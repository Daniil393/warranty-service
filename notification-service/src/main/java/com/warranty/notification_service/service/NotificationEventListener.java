package com.warranty.notification_service.service;

import com.warranty.contracts.event.ClaimStatusChangedEvent;
import jakarta.persistence.EntityManager;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class NotificationEventListener {
    private final NotificationService notifications;
    private final EntityManager db;

    public NotificationEventListener(NotificationService notifications, EntityManager db) {
        this.notifications = notifications;
        this.db = db;
    }

    @RabbitListener(queues = "${app.rabbit.queue}")
    @Transactional
    public void onClaimStatusChanged(@Payload ClaimStatusChangedEvent event,
            @Header(name = AmqpHeaders.MESSAGE_ID, required = false) String id) {
        if (id != null && !remember(id)) return;
        String deleted = "deleted:" + event.claimId();
        if (event.deleted()) {
            remember(deleted);
            notifications.deleteAllForClaim(event.claimId());
        } else if (db.find(ProcessedEvent.class, deleted) == null) {
            notifications.notifyStatusChanged(event);
        }
    }

    private boolean remember(String token) {
        return db.createNativeQuery("insert into notification_inbox(token) values (?1) on conflict do nothing")
                .setParameter(1, token).executeUpdate() == 1;
    }
}
