package com.warranty.notification_service.service;

import com.warranty.contracts.event.ClaimStatusChangedEvent;
import com.warranty.contracts.domain.ClaimStatus;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import java.util.UUID;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:events;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.rabbitmq.listener.simple.auto-startup=false",
        "app.outbox.initial-ms=3600000"
})
class InboxTest {
    @Autowired NotificationEventListener listener;
    @MockitoBean NotificationService service;

    @Test
    void duplicateAndLateEventsDoNotRecreateNotifications() {
        UUID id = UUID.randomUUID();
        var event = new ClaimStatusChangedEvent(id, UUID.randomUUID(), null, ClaimStatus.NEW,
                "Model", "actor", null, LocalDateTime.now());
        listener.onClaimStatusChanged(event, "first");
        listener.onClaimStatusChanged(event, "first");
        listener.onClaimStatusChanged(new ClaimStatusChangedEvent(id, event.customerId(), ClaimStatus.NEW,
                null, null, null, null, LocalDateTime.now(), true), "deleted");
        listener.onClaimStatusChanged(event, "late");
        verify(service).notifyStatusChanged(event);
        verify(service).deleteAllForClaim(id);
    }
}
