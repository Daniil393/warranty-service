package com.warranty.notification_service.service;

import com.warranty.support.service.AuditService;

import com.warranty.contracts.domain.ClaimStatus;
import com.warranty.contracts.domain.Customer;
import com.warranty.contracts.domain.NotificationChannel;
import com.warranty.contracts.domain.NotificationStatus;
import com.warranty.contracts.event.ClaimStatusChangedEvent;
import com.warranty.notification_service.patterns.behavioral.NotificationContentRenderer;
import com.warranty.notification_service.patterns.creational.NotificationSenderFactory;
import com.warranty.notification_service.patterns.structural.NotificationSender;
import com.warranty.notification_service.persistence.NotificationLogEntity;
import com.warranty.notification_service.persistence.NotificationTemplateEntity;
import com.warranty.notification_service.repository.NotificationLogRepository;
import com.warranty.notification_service.repository.NotificationTemplateRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationServiceTest {
    @Test
    void rabbitEventCreatesSentNotificationLog() {
        NotificationTemplateRepository templates = mock(NotificationTemplateRepository.class);
        NotificationLogRepository logs = mock(NotificationLogRepository.class);
        NotificationSenderFactory factory = mock(NotificationSenderFactory.class);
        NotificationContentRenderer renderer = mock(NotificationContentRenderer.class);
        CustomerClient customers = mock(CustomerClient.class);
        UUID customerId = UUID.randomUUID();
        Customer customer = new Customer("Иван Петров", "+79000000001", "client@example.com");
        customer.setId(customerId);
        when(customers.get(customerId)).thenReturn(customer);
        NotificationTemplateEntity template = new NotificationTemplateEntity();
        template.setEventType("READY");
        template.setChannel(NotificationChannel.EMAIL);
        template.setBodyTemplate("Заявка {claimId}: {status}");
        when(templates.findByEventTypeAndActiveTrue("READY")).thenReturn(List.of(template));
        when(renderer.render(any(), any(), any())).thenReturn("Товар готов");
        NotificationSender sender = new NotificationSender() {
            @Override public NotificationChannel channel() { return NotificationChannel.EMAIL; }
            @Override public DeliveryResult send(com.warranty.contracts.domain.Claim claim, String message) {
                return new DeliveryResult(customer.getEmail(), NotificationStatus.SENT, 1);
            }
        };
        when(factory.create(NotificationChannel.EMAIL)).thenReturn(sender);
        NotificationService service = new NotificationService(templates, logs, factory, renderer, customers,
                mock(ClaimsClient.class), mock(AuditService.class));
        ClaimStatusChangedEvent event = new ClaimStatusChangedEvent(UUID.randomUUID(), customerId,
                ClaimStatus.TESTING, ClaimStatus.READY, "DemoBook X15", "engineer", null, LocalDateTime.now());

        service.notifyStatusChanged(event);

        ArgumentCaptor<NotificationLogEntity> captor = ArgumentCaptor.forClass(NotificationLogEntity.class);
        verify(logs).save(captor.capture());
        assertThat(captor.getValue().getClaimId()).isEqualTo(event.claimId());
        assertThat(captor.getValue().getRecipient()).isEqualTo(customer.getEmail());
        assertThat(captor.getValue().getStatus()).isEqualTo(NotificationStatus.SENT);
        assertThat(captor.getValue().getSentAt()).isNotNull();
    }
}
